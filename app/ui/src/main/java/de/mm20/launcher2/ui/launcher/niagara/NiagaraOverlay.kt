package de.mm20.launcher2.ui.launcher.niagara

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.mm20.launcher2.profiles.Profile
import de.mm20.launcher2.search.Application
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.launcher.SharedLauncherActivity
import de.mm20.launcher2.ui.component.ShapedLauncherIcon
import de.mm20.launcher2.ui.locals.LocalDarkTheme
import de.mm20.launcher2.ui.launcher.search.SearchVM
import de.mm20.launcher2.ui.launcher.search.common.SearchableItemVM
import de.mm20.launcher2.ui.launcher.search.listItemViewModel
import de.mm20.launcher2.preferences.ui.SearchUiSettings
import de.mm20.launcher2.searchable.SavableSearchableRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.koin.compose.koinInject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.Collator
import java.text.Normalizer
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private sealed interface NiagaraEntry {
    data class Header(val letter: String) : NiagaraEntry
    data class App(val app: Application, val frequent: Boolean = false) : NiagaraEntry
}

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
    val letterPreview by searchUiSettings.niagaraLetterPreview.collectAsState(true)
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

    val sortedApps by remember(query, sourceApps, drawMode) {
        derivedStateOf {
            val collator = Collator.getInstance(Locale.getDefault())
            val normalizedQuery = query.trim()
            sourceApps
                .distinctBy { it.key }
                .filter {
                    val label = it.labelOverride ?: it.label
                    when {
                        normalizedQuery.isEmpty() -> true
                        // Al dibujar letras: apps cuyo nombre (o alguna palabra) empieza así
                        drawMode -> label.split(' ', '-', '_', '.')
                            .any { word -> word.startsWith(normalizedQuery, ignoreCase = true) }
                        else -> label.contains(normalizedQuery, ignoreCase = true)
                    }
                }
                .sortedWith(
                    compareBy(collator) { it.labelOverride ?: it.label }
                )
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

    val sectionApps = remember(sections) {
        sections.associate { it.letter to it.apps }
    }

    val entries = remember(sections, frequentApps) {
        buildList {
            if (frequentApps.isNotEmpty()) {
                add(NiagaraEntry.Header(FrequentHeader))
                frequentApps.forEach { add(NiagaraEntry.App(it, frequent = true)) }
            }
            sections.forEach { section ->
                add(NiagaraEntry.Header(section.letter))
                section.apps.forEach { add(NiagaraEntry.App(it)) }
            }
        }
    }

    val displayEntries = remember(entries, query) {
        if (query.isBlank()) entries
        else sortedApps.map { NiagaraEntry.App(it) }
    }

    val sectionStart = remember(displayEntries) {
        buildMap {
            displayEntries.forEachIndexed { index, entry ->
                if (entry is NiagaraEntry.Header) {
                    put(entry.letter, index)
                }
            }
        }
    }

    // Letter of the section each list position belongs to, computed once per list
    // instead of on every scroll frame.
    val letterAt = remember(displayEntries) {
        var current: String? = null
        Array(displayEntries.size) { i ->
            (displayEntries[i] as? NiagaraEntry.Header)?.let { current = it.letter }
            current
        }
    }
    val currentLetter = remember(letterAt) {
        derivedStateOf { letterAt.getOrNull(listState.firstVisibleItemIndex) }
    }

    LaunchedEffect(selectedType) {
        if (displayEntries.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                NiagaraClock()
                IconButton(
                    onClick = closeOverlay,
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.close_24px),
                        contentDescription = stringResource(R.string.niagara_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable { focusRequester.requestFocus() }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.search_24px),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_bar_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 17.sp,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { focusManager.clearFocus() }
                        ),
                    )
                }
                if (query.isEmpty()) {
                    IconButton(
                        onClick = {
                            focusManager.clearFocus(force = true)
                            drawMode = true
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.shitari_draw_24px),
                            contentDescription = stringResource(R.string.niagara_draw_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            query = ""
                            focusRequester.requestFocus()
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.close_24px),
                            contentDescription = stringResource(R.string.action_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (visibleProfiles.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    visibleProfiles.forEachIndexed { index, profile ->
                        val label = when (profile.type) {
                            Profile.Type.Work -> stringResource(R.string.apps_profile_work)
                            Profile.Type.Private -> stringResource(R.string.apps_profile_private)
                            else -> stringResource(R.string.apps_profile_main)
                        }
                        val selected = profile.type == selectedType
                        Column(
                            modifier = Modifier.clickable {
                                selectedProfileIndex = index
                                query = ""
                                focusManager.clearFocus()
                            }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onBackground
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 18.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.onBackground
                                        else androidx.compose.ui.graphics.Color.Transparent
                                    )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (locked) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(R.drawable.lock_24px),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(
                                if (selectedType == Profile.Type.Private) {
                                    R.string.profile_private_profile_state_locked
                                } else {
                                    R.string.profile_work_profile_state_locked
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else if (displayEntries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.niagara_no_apps),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Box(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = if (alphabetLeft) 64.dp else 4.dp,
                            top = 4.dp,
                            end = if (alphabetLeft) 4.dp else 64.dp,
                            bottom = if (drawMode) 340.dp else 32.dp,
                        ),
                    ) {
                        items(
                            items = displayEntries,
                            key = {
                                when (it) {
                                    is NiagaraEntry.Header -> "niagara-header-${it.letter}"
                                    is NiagaraEntry.App -> if (it.frequent) {
                                        "niagara-freq-${it.app.key}"
                                    } else {
                                        "niagara-app-${it.app.key}"
                                    }
                                }
                            }
                        ) { entry ->
                            when (entry) {
                                is NiagaraEntry.Header -> {
                                    Text(
                                        text = entry.letter,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.4.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(
                                            start = 8.dp,
                                            top = if (entry.letter == displayEntries.firstOrNull()
                                                    ?.let { (it as? NiagaraEntry.Header)?.letter }) 2.dp else 16.dp,
                                            bottom = 4.dp,
                                        ),
                                    )
                                }
                                is NiagaraEntry.App -> {
                                    NiagaraAppRow(
                                        app = entry.app,
                                        onClick = {
                                            if (it) closeOverlay()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (query.isBlank() && sectionStart.isNotEmpty() && !drawMode) {
                        NiagaraAlphabet(
                            sectionStart = sectionStart,
                            sectionApps = sectionApps,
                            previewEnabled = letterPreview,
                            onLeftSide = alphabetLeft,
                            currentLetter = { currentLetter.value },
                            onJump = { target -> scope.launch { listState.scrollToItem(target) } },
                            onLaunched = { closeOverlay() },
                            modifier = Modifier
                                .align(if (alphabetLeft) Alignment.CenterStart else Alignment.CenterEnd)
                                .padding(
                                    start = if (alphabetLeft) 8.dp else 0.dp,
                                    end = if (alphabetLeft) 0.dp else 24.dp,
                                )
                                .width(32.dp)
                                .fillMaxHeight()
                                .padding(vertical = 8.dp),
                        )
                    }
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

/**
 * Date and time at the top of the overlay. Lives in its own composable and only
 * ticks once per minute, so the clock no longer redraws the whole app list every
 * second. The date is recalculated on every tick, so it changes at midnight.
 */
@Composable
private fun NiagaraClock() {
    val now by produceState(initialValue = java.time.LocalDateTime.now()) {
        while (true) {
            value = java.time.LocalDateTime.now()
            val second = value.second
            val nano = value.nano
            delay(((60 - second) * 1000L - nano / 1_000_000L).coerceAtLeast(200L))
        }
    }
    val locale = Locale.getDefault()
    val dateFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEEE d MMMM", locale) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val date = now.toLocalDate()
    val dateText = remember(date, locale) {
        date.format(dateFormatter)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
            .uppercase(locale)
    }
    Column {
        Text(
            text = dateText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.4.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = now.format(timeFormatter),
            fontSize = 64.sp,
            lineHeight = 68.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-2).sp,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

private const val FrequentHeader = "★"
private const val MaxFrequentApps = 5
private const val MaxPreviewApps = 7

/**
 * Letter strip on the side of the list. Sliding the finger over it jumps through
 * the list. With the letter preview on, a card with the apps of that letter shows
 * up next to the finger: slide sideways onto an app and lift the finger to open it.
 */
@Composable
private fun NiagaraAlphabet(
    sectionStart: Map<String, Int>,
    sectionApps: Map<String, List<Application>>,
    previewEnabled: Boolean,
    onLeftSide: Boolean,
    currentLetter: () -> String?,
    onJump: (Int) -> Unit,
    onLaunched: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var pressedLetter by remember { mutableStateOf<String?>(null) }
    var anchorY by remember { mutableStateOf(0f) }
    var stripHeight by remember { mutableStateOf(0f) }
    var highlighted by remember { mutableIntStateOf(-1) }
    val launchers = remember { mutableMapOf<String, () -> Boolean>() }
    val currentOnLaunched by androidx.compose.runtime.rememberUpdatedState(onLaunched)
    val letters = remember(sectionStart) {
        buildList {
            for (c in 'A'..'Z') add(c.toString())
            // Apps that start with a number or symbol used to be unreachable.
            if (sectionStart.containsKey("#")) add("#")
        }
    }

    val previewHeaderHeight = 64.dp
    val previewRowHeight = 52.dp
    val previewPadding = 8.dp
    val previewGap = 12.dp

    fun previewApps(letter: String?): List<Application> =
        letter?.let { sectionApps[it] }.orEmpty().take(MaxPreviewApps)

    fun previewHeightPx(count: Int): Float = with(density) {
        (previewHeaderHeight + previewRowHeight * count + previewPadding * 2).toPx()
    }

    fun previewTopPx(count: Int): Float {
        val height = previewHeightPx(count)
        val maxTop = (stripHeight - height).coerceAtLeast(0f)
        return (anchorY - with(density) { previewHeaderHeight.toPx() } / 2f)
            .coerceIn(0f, maxTop)
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { stripHeight = it.size.height.toFloat() }
                .pointerInput(sectionStart, letters, previewEnabled, onLeftSide, sectionApps) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastTarget = -1
                        val sideThreshold = 20.dp.toPx()

                        fun jumpTo(y: Float) {
                            val index = ((y / size.height) * letters.size)
                                .toInt()
                                .coerceIn(0, letters.lastIndex)
                            val key = letters[index]
                            anchorY = y
                            if (pressedLetter != key) {
                                pressedLetter = key
                                highlighted = -1
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            // Letters without apps jump to the closest letter that has
                            // some (first the next ones, then the previous ones).
                            val target = sectionStart[key]
                                ?: letters.drop(index + 1).firstNotNullOfOrNull { sectionStart[it] }
                                ?: letters.take(index).asReversed().firstNotNullOfOrNull { sectionStart[it] }
                                ?: return
                            if (target != lastTarget) {
                                lastTarget = target
                                onJump(target)
                            }
                        }

                        fun isInPreview(x: Float): Boolean {
                            if (!previewEnabled) return false
                            return if (onLeftSide) x > size.width + sideThreshold
                            else x < -sideThreshold
                        }

                        fun selectInPreview(y: Float) {
                            val apps = previewApps(pressedLetter)
                            if (apps.isEmpty()) {
                                highlighted = -1
                                return
                            }
                            val top = previewTopPx(apps.size) +
                                    previewHeaderHeight.toPx() + previewPadding.toPx()
                            val index = ((y - top) / previewRowHeight.toPx()).toInt()
                            val newIndex = if (y >= top && index in apps.indices) index else -1
                            if (newIndex != highlighted) {
                                highlighted = newIndex
                                if (newIndex >= 0) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }

                        jumpTo(down.position.y)
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes
                                .firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            if (isInPreview(change.position.x)) {
                                selectInPreview(change.position.y)
                            } else {
                                highlighted = -1
                                jumpTo(change.position.y)
                            }
                            change.consume()
                        }

                        val selectedApp = previewApps(pressedLetter).getOrNull(highlighted)
                        pressedLetter = null
                        highlighted = -1
                        if (selectedApp != null) {
                            val launched = launchers[selectedApp.key]?.invoke() == true
                            if (launched) currentOnLaunched()
                        }
                    }
                },
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val activeLetter = pressedLetter ?: currentLetter()
            for (key in letters) {
                val available = sectionStart.containsKey(key)
                val isActive = activeLetter == key
                val scale by animateFloatAsState(
                    targetValue = if (isActive) 1.35f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "alphabet-scale",
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = key,
                        modifier = Modifier.graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = when {
                                !isActive -> 0f
                                onLeftSide -> 2.dp.toPx()
                                else -> -2.dp.toPx()
                            }
                        },
                        fontSize = 10.sp,
                        lineHeight = 10.sp,
                        fontWeight = if (isActive) FontWeight.Bold
                        else FontWeight.Normal,
                        color = if (isActive) {
                            MaterialTheme.colorScheme.onBackground
                        } else if (available) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                        },
                    )
                }
            }
        }

        val letter = pressedLetter
        val apps = previewApps(letter)
        if (previewEnabled && letter != null && apps.isNotEmpty()) {
            val total = sectionApps[letter]?.size ?: apps.size
            val top = previewTopPx(apps.size)
            val stripWidthPx = with(density) { 32.dp.toPx() }
            val gapPx = with(density) { previewGap.toPx() }
            Column(
                modifier = Modifier
                    .align(if (onLeftSide) Alignment.TopStart else Alignment.TopEnd)
                    .offset {
                        IntOffset(
                            x = if (onLeftSide) (stripWidthPx + gapPx).roundToInt()
                            else -(stripWidthPx + gapPx).roundToInt(),
                            y = top.roundToInt(),
                        )
                    }
                    .wrapContentWidth(
                        align = if (onLeftSide) Alignment.Start else Alignment.End,
                        unbounded = true,
                    )
                    .width(236.dp)
                    .shadow(12.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(previewPadding),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(previewHeaderHeight)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = letter,
                        fontSize = 40.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (total > apps.size) {
                        Text(
                            text = stringResource(R.string.niagara_more_apps, total - apps.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                apps.forEachIndexed { index, app ->
                    NiagaraPreviewRow(
                        app = app,
                        highlighted = index == highlighted,
                        height = previewRowHeight,
                        launchers = launchers,
                    )
                }
            }
        }
    }
}

@Composable
private fun NiagaraPreviewRow(
    app: Application,
    highlighted: Boolean,
    height: androidx.compose.ui.unit.Dp,
    launchers: MutableMap<String, () -> Boolean>,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val iconSizePx = with(density) { 32.dp.roundToPx() }
    val viewModel: SearchableItemVM = listItemViewModel(key = "niagara-preview-${app.key}")

    LaunchedEffect(app, iconSizePx) {
        viewModel.init(app, iconSizePx)
    }
    DisposableEffect(app.key, viewModel) {
        launchers[app.key] = { viewModel.launch(context) }
        onDispose { launchers.remove(app.key) }
    }

    val icon by viewModel.icon.collectAsStateWithLifecycle()
    val background by androidx.compose.animation.animateColorAsState(
        if (highlighted) MaterialTheme.colorScheme.secondaryContainer
        else androidx.compose.ui.graphics.Color.Transparent,
        label = "preview-row",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShapedLauncherIcon(
            size = 32.dp,
            icon = { icon },
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = app.labelOverride ?: app.label,
            style = MaterialTheme.typography.titleSmall,
            color = if (highlighted) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NiagaraAppRow(
    app: Application,
    onClick: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val iconSizePx = with(density) { 40.dp.roundToPx() }
    val viewModel: SearchableItemVM = listItemViewModel(key = "niagara-${app.key}")

    LaunchedEffect(app, iconSizePx) {
        viewModel.init(app, iconSizePx)
    }

    val icon by viewModel.icon.collectAsStateWithLifecycle()
    val badge by viewModel.badge.collectAsStateWithLifecycle(null)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable {
                onClick(viewModel.launch(context))
            }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShapedLauncherIcon(
            size = 40.dp,
            icon = { icon },
            badge = { badge },
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = app.labelOverride ?: app.label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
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
