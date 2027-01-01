package de.mm20.launcher2.ui.settings.main

import de.mm20.launcher2.ui.launcher.widgets.clock.parts.asDateLine
import androidx.compose.ui.unit.offset
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.shape.RoundedCornerShape
import java.util.Date
import android.icu.text.DateFormat
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.mm20.launcher2.preferences.ClockDateFormat
import de.mm20.launcher2.preferences.ClockFont
import de.mm20.launcher2.preferences.ClockWidgetHorizontalAlignment
import de.mm20.launcher2.preferences.ClockWidgetStyle
import de.mm20.launcher2.preferences.ui.ClockWidgetSettings
import de.mm20.launcher2.preferences.ui.UiSettings
import de.mm20.launcher2.themes.DefaultThemeId
import de.mm20.launcher2.themes.inkAccentThemeId
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.base.LocalTime
import de.mm20.launcher2.ui.launcher.widgets.clock.clocks.StudioClock
import de.mm20.launcher2.ui.locals.LocalTimeFormat
import de.mm20.launcher2.ui.theme.wallpaperColorsAsState
import de.mm20.launcher2.ui.utils.isTwentyFourHours
import kotlinx.coroutines.flow.combine
import org.koin.compose.koinInject
import java.util.Locale
import java.util.UUID

/** Todo lo que un estilo cambia de una vez: reloj, fecha y color de acento. */
internal data class LookValues(
    val clock: ClockWidgetStyle,
    val alignment: ClockWidgetHorizontalAlignment = ClockWidgetHorizontalAlignment.Start,
    val dateFormat: ClockDateFormat = ClockDateFormat.DayMonth,
    val clockColor: Int? = null,
    val colors: UUID = DefaultThemeId,
)

private class Look(@StringRes val name: Int, val values: LookValues)

private val Looks = listOf(
    Look(
        R.string.look_ink,
        LookValues(ClockWidgetStyle.Studio(weight = 500, stacked = false, fit = true)),
    ),
    Look(
        R.string.look_poster,
        LookValues(ClockWidgetStyle.Studio(weight = 800, stacked = false, fit = true, poster = true)),
    ),
    Look(
        R.string.look_lapacho,
        LookValues(
            ClockWidgetStyle.Studio(
                font = ClockFont.Rounded, weight = 650, stacked = true, softMinutes = true, fit = true,
            ),
            clockColor = 0xFFFFC2D9.toInt(),
            colors = inkAccentThemeId(2),
        ),
    ),
    Look(
        R.string.look_sigh,
        LookValues(ClockWidgetStyle.Studio(weight = 150, stacked = false, fit = true)),
    ),
    Look(
        R.string.look_newspaper,
        LookValues(
            ClockWidgetStyle.Studio(
                font = ClockFont.Serif, weight = 400, stacked = false, fit = true, poster = true,
            ),
        ),
    ),
    Look(
        R.string.look_outline,
        LookValues(
            ClockWidgetStyle.Studio(weight = 800, stacked = true, outlined = true, fit = true),
            colors = inkAccentThemeId(1),
        ),
    ),
    Look(
        R.string.look_small,
        LookValues(
            ClockWidgetStyle.Studio(weight = 500, stacked = false, size = 0.8f),
            alignment = ClockWidgetHorizontalAlignment.Center,
            dateFormat = ClockDateFormat.Short,
        ),
    ),
)

/**
 * Estilos completos con vista previa en vivo. Se aplican al tocarlos. El primero es siempre como
 * estaba antes de entrar, así que probar no tiene riesgo.
 */
@Composable
internal fun LookPicker(modifier: Modifier = Modifier) {
    val clockSettings: ClockWidgetSettings = koinInject()
    val uiSettings: UiSettings = koinInject()
    val current by remember {
        combine(
            clockSettings.clockStyle,
            clockSettings.horizontalAlignment,
            clockSettings.dateFormat,
            clockSettings.customColor,
            uiSettings.colorsId,
        ) { clock, alignment, date, color, colors ->
            LookValues(clock, alignment, date, color, colors)
        }
    }.collectAsStateWithLifecycle(null)

    var before by remember { mutableStateOf<LookValues?>(null) }
    LaunchedEffect(current != null) { if (before == null) before = current }

    fun apply(values: LookValues) {
        clockSettings.setCompact(false)
        clockSettings.setClockStyle(values.clock)
        clockSettings.setHorizontalAlignment(values.alignment)
        clockSettings.setDateFormat(values.dateFormat)
        clockSettings.setCustomColor(values.clockColor)
        uiSettings.setColorsId(values.colors)
    }

    // Un fondo con los colores del fondo de pantalla real (leer la imagen pide un permiso).
    val colors by wallpaperColorsAsState()
    val wallpaper = remember(colors) {
        fun dim(color: Color) = lerp(color, Color.Black, 0.25f + 0.4f * color.luminance())
        val base = dim(colors.primary)
        Brush.verticalGradient(
            listOf(lerp(base, Color.Black, 0.45f), base, dim(colors.secondary ?: colors.primary))
        )
    }

    val mine = before?.takeIf { values -> Looks.none { it.values == values } }
    LazyRow(
        // De borde a borde de la pantalla, aunque la lista de Ajustes tenga margen.
        modifier = modifier
            .layout { measurable, constraints ->
                val extra = PageMargin.roundToPx() * 2
                val placeable = measurable.measure(constraints.offset(horizontal = extra))
                layout(constraints.maxWidth, placeable.height) {
                    placeable.place(-extra / 2, 0)
                }
            }
            .selectableGroup(),
        contentPadding = PaddingValues(horizontal = PageMargin),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (mine != null) {
            item(key = "mine") {
                LookCard(
                    name = stringResource(R.string.look_mine),
                    values = mine,
                    selected = current == mine,
                    wallpaper = wallpaper,
                    onClick = { apply(mine) },
                )
            }
        }
        items(Looks, key = { it.name }) {
            LookCard(
                name = stringResource(it.name),
                values = it.values,
                selected = current == it.values,
                wallpaper = wallpaper,
                onClick = { apply(it.values) },
            )
        }
    }
}

@Composable
private fun LookCard(
    name: String,
    values: LookValues,
    selected: Boolean,
    wallpaper: Brush,
    onClick: () -> Unit,
) {
    val outline by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
    )
    val inset by animateDpAsState(
        if (selected) 5.dp else 0.dp, MaterialTheme.motionScheme.fastSpatialSpec()
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .width(168.dp)
            .selectable(selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(212.dp)
                .border(2.dp, outline, MaterialTheme.shapes.medium)
                .padding(inset)
                .clip(RoundedCornerShape(if (selected) 21.dp else 26.dp))
                .background(wallpaper)
        ) {
            LookPreview(values)
        }
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
    }
}

/** El inicio en miniatura: se arma a tamaño real y se achica todo junto. */
@Composable
private fun LookPreview(values: LookValues) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val time = LocalTime.current
    val twentyFourHours = LocalTimeFormat.current.isTwentyFourHours(context)
    val align = when (values.alignment) {
        ClockWidgetHorizontalAlignment.Start -> Alignment.Start
        ClockWidgetHorizontalAlignment.Center -> Alignment.CenterHorizontally
        ClockWidgetHorizontalAlignment.End -> Alignment.End
    }
    CompositionLocalProvider(
        LocalDensity provides Density(density.density * PreviewScale, 1f),
        LocalContentColor provides (values.clockColor?.let { Color(it) } ?: Color.White),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(26.dp)
                .clearAndSetSemantics { },
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.Bottom),
            horizontalAlignment = align,
        ) {
            val clock = values.clock as? ClockWidgetStyle.Studio
            // Los demás relojes se eligen y se ven en su propia pantalla.
            StudioClock(
                time = time,
                style = clock ?: ClockWidgetStyle.Studio(weight = 400, stacked = false),
                compact = false,
                twentyFourHours = twentyFourHours,
                showSeconds = false,
                useThemeColor = false,
                darkColors = false,
                textAlign = TextAlign.Center,
            )
            if (clock?.poster != true) {
                val locale = Locale.getDefault()
                val skeleton = when (values.dateFormat) {
                    ClockDateFormat.DayMonth -> "EEEE d MMMM"
                    ClockDateFormat.Short -> "EEE d MMM"
                    ClockDateFormat.Numeric -> "EEE dd/MM"
                    ClockDateFormat.Weekday -> "EEEE"
                    else -> "EEEE, MMMM d, yyyy"
                }
                Text(
                    text = DateFormat.getInstanceForSkeleton(skeleton, locale)
                        .format(Date(time)).asDateLine(locale),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight(550),
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

private val PageMargin = 12.dp
private const val PreviewScale = 0.44f
