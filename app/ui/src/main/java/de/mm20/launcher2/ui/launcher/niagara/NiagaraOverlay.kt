package de.mm20.launcher2.ui.launcher.niagara

import de.mm20.launcher2.ui.theme.card
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.mm20.launcher2.preferences.ui.SearchUiSettings
import de.mm20.launcher2.profiles.Profile
import de.mm20.launcher2.search.Application
import de.mm20.launcher2.search.ResultScore
import de.mm20.launcher2.search.StringNormalizer
import de.mm20.launcher2.searchable.SavableSearchableRepository
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.component.ShapedLauncherIcon
import de.mm20.launcher2.ui.launcher.SharedLauncherActivity
import de.mm20.launcher2.ui.launcher.search.SearchVM
import de.mm20.launcher2.ui.launcher.search.common.SearchableItemVM
import de.mm20.launcher2.ui.launcher.search.listItemViewModel
import de.mm20.launcher2.ui.locals.LocalDarkTheme
import de.mm20.launcher2.ui.base.LocalTime
import de.mm20.launcher2.ui.locals.LocalTimeFormat
import de.mm20.launcher2.ui.theme.launcherSurface
import de.mm20.launcher2.ui.utils.isTwentyFourHours
import java.text.Collator
import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** Una fila de la lista. [initial] es la letra que cuelga al costado de la primera app de cada una. */
private data class DrawerRow(
    val app: Application,
    val letter: String,
    val initial: Boolean,
)

private data class NiagaraSection(
    val letter: String,
    val apps: List<Application>,
)

private fun sectionLetter(label: String): String {
    val normalized = Normalizer.normalize(label, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .trim()
    val first = normalized.firstOrNull()?.uppercaseChar()
    return if (first != null && first in 'A'..'Z') first.toString() else "#"
}

@Composable
fun NiagaraOverlay(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    /** Open the keyboard right away (when the overlay was opened from the search bar). */
    autoFocusSearch: Boolean = false,
) {
    val viewModel: SearchVM = viewModel()
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val closeOverlay = {
        focusManager.clearFocus(force = true)
        onClose()
    }

    var query by rememberSaveable { mutableStateOf("") }
    var drawMode by rememberSaveable { mutableStateOf(false) }
    var selectedProfileIndex by rememberSaveable { mutableIntStateOf(-1) }

    val apps = viewModel.appResults
    val workApps = viewModel.workAppResults
    val privateApps = viewModel.privateSpaceAppResults
    val profiles by viewModel.profiles.collectAsState(emptyList())
    val profileStates by viewModel.profileStates.collectAsState(emptyMap())

    val searchUiSettings: SearchUiSettings = koinInject()
    val searchableRepository: SavableSearchableRepository = koinInject()
    val alphabetLeft by searchUiSettings.niagaraAlphabetLeft.collectAsState(false)
    val slideToOpen by searchUiSettings.niagaraLetterPreview.collectAsState(true)
    val showFrequent by searchUiSettings.niagaraFrequentApps.collectAsState(true)

    LaunchedEffect(Unit) {
        // The app list is already loaded while the search is empty, so there is no
        // need to restart the whole search (that used to run during the opening
        // animation).
        viewModel.search("")
        if (autoFocusSearch) {
            try {
                focusRequester.requestFocus()
            } catch (_: IllegalStateException) {
            }
        } else {
            focusManager.clearFocus(force = true)
        }
    }

    // Pressing the home button while the overlay is open closes it, like the
    // normal app drawer does.
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val currentCloseOverlay by androidx.compose.runtime.rememberUpdatedState(closeOverlay)
    DisposableEffect(lifecycleOwner) {
        var wasPaused = false
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> wasPaused = true
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    val activity = context.findActivity() as? SharedLauncherActivity
                    if (wasPaused && activity?.isNewIntent == true) {
                        currentCloseOverlay()
                    }
                    wasPaused = false
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val visibleProfiles = remember(profiles, profileStates) {
        profiles.filter { profileStates[it.type]?.hidden == false }
    }
    val selectedProfile = visibleProfiles.getOrNull(selectedProfileIndex)
        ?: visibleProfiles.firstOrNull()
    val selectedType = selectedProfile?.type
    val locked = selectedType?.let { profileStates[it]?.locked } == true

    val sourceApps: List<Application> = when {
        visibleProfiles.size > 1 && selectedType == Profile.Type.Work -> workApps
        visibleProfiles.size > 1 && selectedType == Profile.Type.Private -> privateApps
        else -> apps
    }

    val normalizer: StringNormalizer = koinInject()
    val normalizedLabels = remember(sourceApps, normalizer) {
        sourceApps.associate { it.key to normalizer.normalize(it.labelOverride ?: it.label) }
    }
    val sortedApps = remember(query, sourceApps, drawMode, normalizedLabels) {
        val collator = Collator.getInstance(Locale.getDefault())
        val byName = compareBy<Application, String>(collator) { it.labelOverride ?: it.label }
        val text = normalizer.normalize(query.trim())
        val all = sourceApps.distinctBy { it.key }
        when {
            text.isEmpty() -> all.sortedWith(byName)
            // Al dibujar letras: apps cuyo nombre (o alguna palabra) empieza así.
            drawMode -> all
                .filter { app ->
                    normalizedLabels[app.key].orEmpty()
                        .split(' ', '-', '_', '.')
                        .any { it.startsWith(text) }
                }
                .sortedWith(byName)
            // Al escribir: el mismo puntaje que el resto del buscador, la más parecida primero.
            else -> all
                .map { app ->
                    app to ResultScore.from(
                        query = text,
                        primaryFields = listOf(normalizedLabels[app.key].orEmpty()),
                    )
                }
                .filter { (_, score) -> score.score >= ResultScore.MatchThreshold }
                .sortedWith(
                    compareByDescending<Pair<Application, ResultScore>> { it.second }
                        .thenComparing({ it.first }, byName)
                )
                .map { it.first }
        }
    }

    val sections = remember(sortedApps) {
        sortedApps
            .groupBy { sectionLetter(it.labelOverride ?: it.label) }
            .entries
            .sortedWith(
                compareBy<Map.Entry<String, List<Application>>> { if (it.key == "#") 1 else 0 }
                    .thenBy { it.key }
            )
            .map { NiagaraSection(it.key, it.value) }
    }

    val appKeys = remember(sortedApps) { sortedApps.map { it.key } }
    val frequentKeys by remember(appKeys, showFrequent) {
        if (showFrequent && appKeys.isNotEmpty()) {
            searchableRepository.sortByRelevance(appKeys).map { it.take(MaxFrequentApps) }
        } else {
            flowOf(emptyList())
        }
    }.collectAsState(emptyList())
    val frequentApps = remember(frequentKeys, sortedApps) {
        val byKey = sortedApps.associateBy { it.key }
        frequentKeys.mapNotNull { byKey[it] }
    }

    val rows = remember(sections, sortedApps, query) {
        if (query.isBlank()) {
            sections.flatMap { section ->
                section.apps.mapIndexed { i, app ->
                    DrawerRow(app, section.letter, initial = i == 0)
                }
            }
        } else {
            sortedApps.map {
                DrawerRow(it, sectionLetter(it.labelOverride ?: it.label), initial = false)
            }
        }
    }
    val letters = remember(sections) { sections.map { it.letter } }

    // La portada (hora, más usadas) va antes de las filas y solo si no se está buscando.
    val showIntro = query.isBlank()
    val introItems = if (showIntro) IntroItems else 0
    val firstRowOf = remember(rows) {
        buildMap { rows.forEachIndexed { i, row -> putIfAbsent(row.letter, i) } }
    }
    val currentLetter = remember(rows, introItems) {
        derivedStateOf {
            rows.getOrNull((listState.firstVisibleItemIndex - introItems).coerceAtLeast(0))?.letter
        }
    }

    LaunchedEffect(selectedType, query) {
        listState.scrollToItem(0)
    }

    val alphabet = rememberAlphabetState()
    var hoveredKey by remember { mutableStateOf<String?>(null) }
    val launchers = remember { mutableMapOf<String, () -> Boolean>() }
    val launchOnEnter by searchUiSettings.launchOnEnter.collectAsState(false)
    val haptics = LocalHapticFeedback.current

    BackHandler {
        if (drawMode) {
            drawMode = false
            query = ""
        } else if (query.isNotEmpty()) {
            query = ""
            focusManager.clearFocus()
        } else {
            closeOverlay()
        }
    }

    val darkTheme = LocalDarkTheme.current
    val view = LocalView.current

    DisposableEffect(view, darkTheme) {
        val activity = view.context.findActivity()
        val controller = activity?.let {
            WindowInsetsControllerCompat(it.window, view)
        }
        val previousStatusIcons = controller?.isAppearanceLightStatusBars
        val previousNavIcons = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = !darkTheme
        controller?.isAppearanceLightNavigationBars = !darkTheme
        onDispose {
            if (previousStatusIcons != null) {
                controller?.isAppearanceLightStatusBars = previousStatusIcons
            }
            if (previousNavIcons != null) {
                controller?.isAppearanceLightNavigationBars = previousNavIcons
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { total = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        total += dragAmount
                        if (total > 96.dp.toPx()) {
                            total = 0f
                            closeOverlay()
                        }
                    }
                )
            }
    ) {
        val bars = WindowInsets.systemBars.asPaddingValues()
        val topInset = bars.calculateTopPadding()
        val bottomInset = bars.calculateBottomPadding()
        val rowHeightPx = with(density) { RowHeight.toPx() }

        if (locked) {
            DrawerMessage(
                icon = R.drawable.lock_24px,
                text = stringResource(
                    if (selectedType == Profile.Type.Private) {
                        R.string.profile_private_profile_state_locked
                    } else {
                        R.string.profile_work_profile_state_locked
                    }
                ),
            )
        } else if (rows.isEmpty() && query.isNotBlank()) {
            DrawerMessage(
                icon = R.drawable.search_24px,
                text = stringResource(R.string.niagara_no_apps),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = if (alphabetLeft) AlphabetRailWidth else 8.dp,
                    end = if (alphabetLeft) 8.dp else AlphabetRailWidth,
                    top = topInset + 8.dp,
                    bottom = bottomInset + if (drawMode) 340.dp else SearchFieldSpace + 24.dp,
                ),
            ) {
                if (showIntro) {
                    item(key = "intro-clock", contentType = "intro") {
                        DrawerHeader(
                            onClose = closeOverlay,
                            modifier = Modifier.dimWhile(alphabet),
                        )
                    }
                    item(key = "intro-extras", contentType = "intro") {
                        Column(modifier = Modifier.dimWhile(alphabet)) {
                            if (visibleProfiles.size > 1) {
                                ProfileTabs(
                                    profiles = visibleProfiles.map { it.type },
                                    selected = selectedType,
                                    onSelect = {
                                        selectedProfileIndex = it
                                        focusManager.clearFocus()
                                    },
                                )
                            }
                            if (frequentApps.isNotEmpty() && !locked) {
                                FrequentRow(
                                    apps = frequentApps,
                                    onLaunched = closeOverlay,
                                )
                            }
                        }
                    }
                }
                if (!locked) {
                    itemsIndexed(
                        items = rows,
                        key = { _, row -> row.app.key },
                        contentType = { _, _ -> "app" },
                    ) { index, row ->
                        DrawerAppRow(
                            row = row,
                            alphabet = alphabet,
                            highlighted = hoveredKey == row.app.key ||
                                    launchOnEnter && query.isNotBlank() && index == 0,
                            launchers = launchers,
                            onLaunched = closeOverlay,
                        )
                    }
                }
            }

            if (showIntro && letters.size > 1 && !drawMode && !locked) {
                AlphabetRail(
                    state = alphabet,
                    letters = letters,
                    current = { currentLetter.value },
                    onLeftSide = alphabetLeft,
                    canHover = slideToOpen,
                    onLetter = { letter, y ->
                        val target = firstRowOf[letter]
                        if (target != null) {
                            // La primera app de la letra queda a la altura del dedo.
                            val offset = y - with(density) { (topInset + 8.dp).toPx() } - rowHeightPx / 2f
                            listState.requestScrollToItem(
                                index = target + introItems,
                                scrollOffset = -offset.roundToInt(),
                            )
                        }
                    },
                    onHover = { y ->
                        val key = y?.let { listState.rowAt(it)?.key as? String }
                            ?.takeIf { it in launchers }
                        if (key != hoveredKey) {
                            hoveredKey = key
                            if (key != null) {
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            }
                        }
                    },
                    onRelease = { launch ->
                        val key = hoveredKey
                        hoveredKey = null
                        if (launch && key != null && launchers[key]?.invoke() == true) {
                            closeOverlay()
                        }
                    },
                    bottomInset = bottomInset + SearchFieldSpace,
                    modifier = Modifier
                        .align(if (alphabetLeft) Alignment.CenterStart else Alignment.CenterEnd)
                        .width(AlphabetRailWidth)
                        .fillMaxHeight(),
                )
            }

            if (!drawMode) {
                val page = MaterialTheme.colorScheme.background
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0f to page.copy(alpha = 0f),
                                0.45f to page.copy(alpha = 0.92f),
                                1f to page,
                            )
                        )
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 8.dp)
                ) {
                    DrawerSearchField(
                        query = query,
                        onQueryChange = { query = it },
                        focusRequester = focusRequester,
                        onDraw = {
                            focusManager.clearFocus(force = true)
                            drawMode = true
                        },
                        onSearch = {
                            val first = rows.firstOrNull()?.app?.key
                            if (launchOnEnter && query.isNotBlank() && first != null) {
                                if (launchers[first]?.invoke() == true) closeOverlay()
                            } else {
                                focusManager.clearFocus()
                            }
                        },
                    )
                }
            }
        }

        if (drawMode) {
            HandwritingPad(
                query = query,
                onLetter = { query += it.lowercaseChar() },
                onBackspace = { query = query.dropLast(1) },
                onClose = {
                    drawMode = false
                    query = ""
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .fillMaxWidth()
                    .height(320.dp),
            )
        }
    }
}

private const val MaxFrequentApps = 5

/** Elementos de la portada: la hora y las más usadas. */
private const val IntroItems = 2
private val RowHeight = 58.dp
private val InitialWidth = 36.dp

/** Alto que ocupa el buscador de abajo, con su margen. */
private val SearchFieldSpace = 72.dp

/** La portada se apaga mientras el dedo recorre el abecedario. */
private fun Modifier.dimWhile(alphabet: AlphabetState) = graphicsLayer {
    alpha = 1f - 0.72f * alphabet.amount.coerceIn(0f, 1f)
}

private fun LazyListState.rowAt(y: Float): LazyListItemInfo? {
    val position = y + layoutInfo.viewportStartOffset
    return layoutInfo.visibleItemsInfo.firstOrNull {
        it.contentType == "app" && position >= it.offset && position < it.offset + it.size
    }
}

/** La hora y la fecha arriba de la lista. Se va con el desplazamiento. */
@Composable
private fun DrawerHeader(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val time = LocalTime.current
    val timeFormat = LocalTimeFormat.current
    val locale = Locale.getDefault()
    val twentyFourHours = timeFormat.isTwentyFourHours(context)
    val zoned = remember(time) { Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()) }
    val hour = remember(time, twentyFourHours, locale) {
        zoned.format(DateTimeFormatter.ofPattern(if (twentyFourHours) "HH:mm" else "h:mm", locale))
    }
    val date = remember(zoned.toLocalDate(), locale) {
        val skeleton = android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM")
        zoned.format(DateTimeFormatter.ofPattern(skeleton, locale))
            .let { if (locale.language == "es") it.replaceFirst(", ", " ") else it }
            .replaceFirstChar { it.titlecase(locale) }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = InitialWidth, top = 20.dp, bottom = 20.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = hour,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = date,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onClose) {
            Icon(
                painter = painterResource(R.drawable.close_24px),
                contentDescription = stringResource(R.string.niagara_close),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProfileTabs(
    profiles: List<Profile.Type>,
    selected: Profile.Type?,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.padding(start = InitialWidth - 14.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        profiles.forEachIndexed { index, type ->
            val isSelected = type == selected
            Text(
                text = when (type) {
                    Profile.Type.Work -> stringResource(R.string.apps_profile_work)
                    Profile.Type.Private -> stringResource(R.string.apps_profile_private)
                    else -> stringResource(R.string.apps_profile_main)
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
                    )
                    .selectable(selected = isSelected, role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }
    }
}

/** Las apps que más se abren, en una fila de íconos. */
@Composable
private fun FrequentRow(
    apps: List<Application>,
    onLaunched: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = InitialWidth - 8.dp, end = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        for (app in apps) {
            key(app.key) {
                val context = LocalContext.current
                val viewModel = appIconViewModel(app, "drawer-frequent-${app.key}", 48.dp)
                val icon by viewModel.icon.collectAsStateWithLifecycle()
                val badge by viewModel.badge.collectAsStateWithLifecycle(null)
                val label = app.labelOverride ?: app.label
                Box(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable { if (viewModel.launch(context)) onLaunched() }
                        .semantics { contentDescription = label }
                        .padding(8.dp)
                ) {
                    ShapedLauncherIcon(size = 48.dp, icon = { icon }, badge = { badge })
                }
            }
        }
        // Con menos de cinco, los íconos quedan en su columna en lugar de separarse.
        repeat(MaxFrequentApps - apps.size) { Spacer(Modifier.size(64.dp)) }
    }
}

@Composable
private fun appIconViewModel(app: Application, key: String, size: Dp): SearchableItemVM {
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val viewModel: SearchableItemVM = listItemViewModel(key = key)
    LaunchedEffect(app, sizePx) { viewModel.init(app, sizePx) }
    return viewModel
}

@Composable
private fun DrawerAppRow(
    row: DrawerRow,
    alphabet: AlphabetState,
    highlighted: Boolean,
    launchers: MutableMap<String, () -> Boolean>,
    onLaunched: () -> Unit,
) {
    val context = LocalContext.current
    val app = row.app
    val viewModel = appIconViewModel(app, "drawer-${app.key}", 42.dp)
    DisposableEffect(app.key, viewModel) {
        launchers[app.key] = { viewModel.launch(context) }
        onDispose { launchers.remove(app.key) }
    }
    val icon by viewModel.icon.collectAsStateWithLifecycle()
    val badge by viewModel.badge.collectAsStateWithLifecycle(null)
    val highlight by animateColorAsState(
        if (highlighted) MaterialTheme.colorScheme.surfaceContainerHigh
        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0f),
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "drawer-row",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(RowHeight)
            .graphicsLayer {
                // Con el dedo en el abecedario quedan prendidas solo las apps de esa letra.
                val lit = highlighted || alphabet.letter == row.letter
                alpha = if (lit) 1f else 1f - 0.72f * alphabet.amount.coerceIn(0f, 1f)
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.width(InitialWidth - 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (row.initial) {
                Text(
                    text = row.letter,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight(650),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(MaterialTheme.shapes.medium)
                .drawBehind { drawRect(highlight) }
                .clickable { if (viewModel.launch(context)) onLaunched() }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShapedLauncherIcon(size = 42.dp, icon = { icon }, badge = { badge })
            Text(
                text = app.labelOverride ?: app.label,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MaterialTheme.typography.titleMedium.fontFamily,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 16.dp),
            )
        }
    }
}

@Composable
private fun DrawerSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onDraw: () -> Unit,
    onSearch: () -> Unit,
) {
    val style = MaterialTheme.typography.bodyLarge
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .launcherSurface(
                MaterialTheme.shapes.extraLarge,
                MaterialTheme.colorScheme.card,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { focusRequester.requestFocus() }
            .padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.search_24px),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp)
                .focusRequester(focusRequester),
            singleLine = true,
            textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_bar_placeholder),
                            style = style,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    field()
                }
            },
        )
        IconButton(
            onClick = {
                if (query.isEmpty()) {
                    onDraw()
                } else {
                    onQueryChange("")
                    focusRequester.requestFocus()
                }
            },
        ) {
            Icon(
                painter = painterResource(
                    if (query.isEmpty()) R.drawable.shitari_draw_24px else R.drawable.close_24px
                ),
                contentDescription = stringResource(
                    if (query.isEmpty()) R.string.niagara_draw_search else R.string.action_clear
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BoxScope.DrawerMessage(
    @DrawableRes icon: Int,
    text: String,
) {
    Column(
        modifier = Modifier
            .align(Alignment.Center)
            .padding(horizontal = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun NiagaraEdgeHandle(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val threshold = with(density) { 28.dp.toPx() }
    val description = stringResource(R.string.niagara_open)
    val view = LocalView.current

    DisposableEffect(view) {
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                view.systemGestureExclusionRects = emptyList()
            }
        }
    }

    Box(
        modifier = modifier
            .width(30.dp)
            .height(180.dp)
            .onGloballyPositioned { coordinates ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val bounds = coordinates.boundsInRoot()
                    view.systemGestureExclusionRects = listOf(
                        android.graphics.Rect(
                            bounds.left.roundToInt(),
                            bounds.top.roundToInt(),
                            bounds.right.roundToInt(),
                            bounds.bottom.roundToInt()
                        )
                    )
                }
            }
            .semantics { contentDescription = description }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var total = 0f
                    var moved = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val dx = change.positionChange().x
                        total += dx
                        if (abs(total) > viewConfiguration.touchSlop) {
                            moved = true
                        }
                        if (moved) {
                            change.consume()
                        }
                        if (total < -threshold) {
                            onOpen()
                            break
                        }
                    }
                    if (!moved) {
                        onOpen()
                    }
                }
            },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f))
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
