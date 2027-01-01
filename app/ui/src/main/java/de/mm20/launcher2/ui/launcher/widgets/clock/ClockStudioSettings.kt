package de.mm20.launcher2.ui.launcher.widgets.clock

import de.mm20.launcher2.ui.component.SheetTitle
import de.mm20.launcher2.ui.component.SheetGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.preferences.ClockDateFormat
import de.mm20.launcher2.preferences.ClockFont
import de.mm20.launcher2.preferences.ClockSeparator
import de.mm20.launcher2.preferences.ClockWidgetHorizontalAlignment
import de.mm20.launcher2.preferences.ClockWidgetStyle
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.component.colorpicker.HctColorPicker
import de.mm20.launcher2.ui.component.colorpicker.rememberHctColorPickerState
import de.mm20.launcher2.ui.component.preferences.ListPreference
import de.mm20.launcher2.ui.component.preferences.SliderPreference
import de.mm20.launcher2.ui.component.preferences.SwitchPreference
import de.mm20.launcher2.ui.launcher.widgets.clock.clocks.rememberClockFontFamily
import kotlin.math.roundToInt

private val ClockPresetColors = listOf(
    0xFFFFFFFF,
    0xFFF5F0E6,
    0xFFFFD6A5,
    0xFFFFADAD,
    0xFFFF6B6B,
    0xFFFFC75F,
    0xFFCAFFBF,
    0xFF9BF6FF,
    0xFFA0C4FF,
    0xFFBDB2FF,
    0xFFFFC6FF,
    0xFF1E1E1E,
).map { it.toInt() }

/**
 * Opciones del reloj "Estudio": fuente, tamaño, grosor, espaciado y formato.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClockStudioSettings(
    style: ClockWidgetStyle.Studio,
    onChange: (ClockWidgetStyle.Studio) -> Unit,
) {
    SheetTitle(stringResource(R.string.clock_studio_title))
    SheetGroup {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
                text = stringResource(R.string.clock_studio_font),
                style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (font in ClockFont.entries) {
                    val family = rememberClockFontFamily(font)
                    FilterChip(
                        selected = style.font == font,
                        onClick = { onChange(style.copy(font = font)) },
                        label = {
                            Text(
                                text = clockFontLabel(font),
                                style = TextStyle(
                                    fontFamily = family
                                        ?: MaterialTheme.typography.labelLarge.fontFamily,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                        },
                    )
                }
            }
            SwitchPreference(
                title = stringResource(R.string.clock_studio_fit),
                summary = stringResource(R.string.clock_studio_fit_summary),
                icon = R.drawable.text_fields_24px,
                value = style.fit,
                onValueChanged = { onChange(style.copy(fit = it)) },
            )
            AnimatedVisibility(style.fit) {
                SwitchPreference(
                    title = stringResource(R.string.clock_studio_poster),
                    summary = stringResource(R.string.clock_studio_poster_summary),
                    icon = R.drawable.today_24px,
                    value = style.poster,
                    onValueChanged = { onChange(style.copy(poster = it)) },
                )
            }
            SliderPreference(
                title = stringResource(R.string.clock_studio_size),
                icon = R.drawable.format_size_24px,
                value = style.size,
                min = 0.5f,
                max = 1.6f,
                step = 0.1f,
                onValueChanged = { onChange(style.copy(size = it)) },
                label = { Text(percent(it), modifier = Modifier.padding(start = 16.dp)) },
            )
            SliderPreference(
                title = stringResource(R.string.clock_studio_weight),
                icon = R.drawable.weight_24px,
                value = style.weight,
                min = 100,
                max = 900,
                step = 100,
                onValueChanged = { onChange(style.copy(weight = it)) },
            )
            // A medida, el espacio entre letras sale del ancho de la pantalla.
            AnimatedVisibility(!style.fit) {
            SliderPreference(
                title = stringResource(R.string.clock_studio_letter_spacing),
                icon = R.drawable.format_letter_spacing_24px,
                value = style.letterSpacing,
                min = -0.1f,
                max = 0.2f,
                step = 0.02f,
                onValueChanged = { onChange(style.copy(letterSpacing = it)) },
                label = {
                    Text(
                        text = "${(it * 100).roundToInt()}",
                        modifier = Modifier.padding(start = 16.dp)
                    )
                },
            )
            }
            SwitchPreference(
                title = stringResource(R.string.clock_studio_stacked),
                summary = stringResource(R.string.clock_studio_stacked_summary),
                icon = R.drawable.format_line_spacing_24px,
                value = style.stacked,
                onValueChanged = { onChange(style.copy(stacked = it)) },
            )
            AnimatedVisibility(!style.stacked) {
                Column {
                    Text(
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
                        text = stringResource(R.string.clock_studio_separator),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (sep in ClockSeparator.entries) {
                            FilterChip(
                                selected = style.separator == sep,
                                onClick = { onChange(style.copy(separator = sep)) },
                                label = {
                                    Text(
                                        when (sep) {
                                            ClockSeparator.Colon -> "12:45"
                                            ClockSeparator.Dot -> "12.45"
                                            ClockSeparator.Space -> "12 45"
                                            ClockSeparator.None -> "1245"
                                        }
                                    )
                                },
                            )
                        }
                    }
                }
            }
            SwitchPreference(
                title = stringResource(R.string.clock_studio_leading_zero),
                summary = stringResource(R.string.clock_studio_leading_zero_summary),
                icon = R.drawable._123_24px,
                value = style.leadingZero,
                onValueChanged = { onChange(style.copy(leadingZero = it)) },
            )
            SwitchPreference(
                title = stringResource(R.string.clock_studio_am_pm),
                icon = R.drawable.schedule_24px,
                value = style.showAmPm,
                onValueChanged = { onChange(style.copy(showAmPm = it)) },
            )
            SwitchPreference(
                title = stringResource(R.string.clock_studio_soft_minutes),
                summary = stringResource(R.string.clock_studio_soft_minutes_summary),
                icon = R.drawable.opacity_24px,
                value = style.softMinutes,
                onValueChanged = { onChange(style.copy(softMinutes = it)) },
            )
            SwitchPreference(
                title = stringResource(R.string.clock_studio_italic),
                icon = R.drawable.text_fields_24px,
                value = style.italic,
                onValueChanged = { onChange(style.copy(italic = it)) },
            )
            SwitchPreference(
                title = stringResource(R.string.clock_variant_outlined),
                icon = R.drawable.shape_line_24px,
                value = style.outlined,
                onValueChanged = { onChange(style.copy(outlined = it)) },
            )
        }
    }
}

/**
 * Color propio del reloj y la fecha. null = automático (según el fondo).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClockColorSettings(
    customColor: Int?,
    onChange: (Int?) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    SheetGroup(modifier = Modifier.padding(top = 16.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.palette_24px),
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 16.dp),
                )
                Text(
                    text = stringResource(R.string.clock_custom_color),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            FlowRow(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Automático
                Swatch(
                    color = null,
                    selected = customColor == null,
                    onClick = {
                        showPicker = false
                        onChange(null)
                    },
                )
                for (c in ClockPresetColors) {
                    Swatch(
                        color = Color(c),
                        selected = customColor == c,
                        onClick = {
                            showPicker = false
                            onChange(c)
                        },
                    )
                }
                // Color a elección
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (showPicker) 3.dp else 1.dp,
                            color = MaterialTheme.colorScheme.outline,
                            shape = CircleShape,
                        )
                        .clickable { showPicker = !showPicker },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.add_24px), null, modifier = Modifier.size(20.dp))
                }
            }
            AnimatedVisibility(showPicker) {
                val pickerState = rememberHctColorPickerState(
                    initialColor = Color(customColor ?: 0xFFFFFFFF.toInt()),
                    onColorChanged = { onChange(it.toArgb()) },
                )
                HctColorPicker(
                    state = pickerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun Swatch(
    color: Color?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .then(
                if (color != null) Modifier.background(color)
                else Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (color == null) {
            Icon(painterResource(R.drawable.wand_stars_20px), null, modifier = Modifier.size(18.dp))
        } else if (selected) {
            Icon(
                painterResource(R.drawable.check_20px),
                null,
                tint = if (color.approxLuminance() > 0.5f) Color.Black else Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun Color.approxLuminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/**
 * Posición horizontal del reloj (izquierda, centro, derecha).
 */
@Composable
fun ClockHorizontalAlignmentSettings(
    value: ClockWidgetHorizontalAlignment,
    onChange: (ClockWidgetHorizontalAlignment) -> Unit,
) {
    SheetTitle(stringResource(R.string.clock_horizontal_position))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        ToggleButton(
            modifier = Modifier.weight(1f),
            checked = value == ClockWidgetHorizontalAlignment.Start,
            onCheckedChange = { if (it) onChange(ClockWidgetHorizontalAlignment.Start) },
            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
        ) {
            Text(stringResource(R.string.clock_position_start))
        }
        ToggleButton(
            modifier = Modifier.weight(1f),
            checked = value == ClockWidgetHorizontalAlignment.Center,
            onCheckedChange = { if (it) onChange(ClockWidgetHorizontalAlignment.Center) },
            shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
        ) {
            Text(stringResource(R.string.clock_position_center))
        }
        ToggleButton(
            modifier = Modifier.weight(1f),
            checked = value == ClockWidgetHorizontalAlignment.End,
            onCheckedChange = { if (it) onChange(ClockWidgetHorizontalAlignment.End) },
            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
        ) {
            Text(stringResource(R.string.clock_position_end))
        }
    }
}

/**
 * Formato de la fecha debajo del reloj.
 */
@Composable
fun ClockDateFormatSettings(
    format: ClockDateFormat,
    uppercase: Boolean,
    onFormatChange: (ClockDateFormat) -> Unit,
    onUppercaseChange: (Boolean) -> Unit,
) {
    ListPreference(
        title = stringResource(R.string.clock_date_format),
        icon = R.drawable.calendar_today_24px,
        value = format,
        onValueChanged = onFormatChange,
        items = listOf(
            stringResource(R.string.clock_date_format_default) to ClockDateFormat.Default,
            stringResource(R.string.clock_date_format_day_month) to ClockDateFormat.DayMonth,
            stringResource(R.string.clock_date_format_short) to ClockDateFormat.Short,
            stringResource(R.string.clock_date_format_numeric) to ClockDateFormat.Numeric,
            stringResource(R.string.clock_date_format_weekday) to ClockDateFormat.Weekday,
        )
    )
    SwitchPreference(
        title = stringResource(R.string.clock_date_uppercase),
        icon = R.drawable.format_size_24px,
        value = uppercase,
        onValueChanged = onUppercaseChange,
    )
}

@Composable
private fun clockFontLabel(font: ClockFont): String = when (font) {
    ClockFont.Default -> stringResource(R.string.clock_font_default)
    ClockFont.SansFlex -> stringResource(R.string.clock_font_modern)
    ClockFont.Rounded -> stringResource(R.string.clock_font_rounded)
    ClockFont.Condensed -> stringResource(R.string.clock_font_condensed)
    ClockFont.Wide -> stringResource(R.string.clock_font_wide)
    ClockFont.Serif -> stringResource(R.string.clock_font_serif)
    ClockFont.Mono -> stringResource(R.string.clock_font_mono)
    ClockFont.Handwriting -> stringResource(R.string.clock_font_handwriting)
}

private fun percent(value: Float): String = "${(value * 100).roundToInt()}%"
