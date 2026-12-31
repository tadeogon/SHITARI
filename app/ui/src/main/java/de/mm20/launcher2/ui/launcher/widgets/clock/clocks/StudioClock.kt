package de.mm20.launcher2.ui.launcher.widgets.clock.clocks

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import de.mm20.launcher2.preferences.ClockFont
import de.mm20.launcher2.preferences.ClockSeparator
import de.mm20.launcher2.preferences.ClockWidgetStyle
import de.mm20.launcher2.ui.ktx.toPixels
import de.mm20.launcher2.ui.locals.LocalDarkTheme
import de.mm20.launcher2.ui.theme.typography.fontfamily.GoogleSansFlex
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Reloj de texto personalizable: fuente, grosor, tamaño, espaciado, separador,
 * una o dos líneas, cursiva, contorno y minutos suaves.
 */
@Composable
fun StudioClock(
    time: Long,
    style: ClockWidgetStyle.Studio,
    compact: Boolean,
    twentyFourHours: Boolean,
    showSeconds: Boolean,
    useThemeColor: Boolean,
    darkColors: Boolean,
    textAlign: TextAlign = TextAlign.Center,
) {
    val color = if (useThemeColor) {
        if (!darkColors) {
            if (LocalDarkTheme.current) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.primaryContainer
        } else {
            if (LocalDarkTheme.current) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.primary
        }
    } else {
        LocalContentColor.current
    }

    val stacked = style.stacked && !compact

    val hourPattern = when {
        twentyFourHours && style.leadingZero -> "HH"
        twentyFourHours -> "H"
        style.leadingZero -> "hh"
        else -> "h"
    }
    val locale = Locale.getDefault()
    val hours = SimpleDateFormat(hourPattern, locale).format(time)
    val minutes = SimpleDateFormat("mm", locale).format(time)
    val seconds = SimpleDateFormat("ss", locale).format(time)
    val amPm = SimpleDateFormat("a", locale).format(time).lowercase(locale)

    val separator = when {
        stacked -> "\n"
        style.separator == ClockSeparator.Colon -> ":"
        style.separator == ClockSeparator.Dot -> "."
        style.separator == ClockSeparator.Space -> " "
        else -> ""
    }

    val softColor = color.copy(alpha = color.alpha * 0.55f)

    val text = buildAnnotatedString {
        append(hours)
        if (style.softMinutes && !stacked) {
            withStyle(SpanStyle(color = softColor)) { append(separator) }
        } else {
            append(separator)
        }
        if (style.softMinutes) {
            withStyle(SpanStyle(color = softColor)) { append(minutes) }
        } else {
            append(minutes)
        }
        if (showSeconds && !compact) {
            withStyle(SpanStyle(fontSize = 0.35.em, color = softColor)) {
                append(" $seconds")
            }
        }
        if (style.showAmPm && !twentyFourHours) {
            withStyle(SpanStyle(fontSize = 0.3.em, color = softColor)) {
                append(" $amPm")
            }
        }
    }

    val fontFamily = rememberClockFontFamily(style.font)
    val baseSize = when {
        compact -> 48f
        stacked -> 100f
        else -> 76f
    }
    val maxSize = (baseSize * style.size.coerceIn(0.4f, 2f)).sp
    val strokeWidth = 2.dp.toPixels()

    val textStyle = MaterialTheme.typography.displayLarge.copy(
        fontFamily = fontFamily ?: MaterialTheme.typography.displayLarge.fontFamily,
        fontWeight = FontWeight(style.weight.coerceIn(100, 900)),
        fontStyle = if (style.italic) FontStyle.Italic else FontStyle.Normal,
        fontSize = maxSize,
        letterSpacing = style.letterSpacing.em,
        fontFeatureSettings = "tnum",
        textAlign = textAlign,
        lineHeight = if (stacked) 0.88.em else 1.em,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both,
        ),
        drawStyle = if (style.outlined) Stroke(width = strokeWidth) else Fill,
        color = color,
    )

    BasicText(
        modifier = Modifier,
        text = text,
        style = textStyle,
        softWrap = false,
        maxLines = if (stacked) 2 else 1,
        autoSize = TextAutoSize.StepBased(
            minFontSize = 20.sp,
            maxFontSize = maxSize,
            stepSize = 2.sp,
        ),
    )
}

@Composable
fun rememberClockFontFamily(font: ClockFont): FontFamily? {
    return remember(font) {
        when (font) {
            ClockFont.Default -> null
            ClockFont.SansFlex -> GoogleSansFlex(mapOf("opsz" to 144f))
            ClockFont.Rounded -> GoogleSansFlex(mapOf("opsz" to 144f, "ROND" to 100f))
            ClockFont.Condensed -> GoogleSansFlex(mapOf("opsz" to 144f, "wdth" to 40f))
            ClockFont.Wide -> GoogleSansFlex(mapOf("opsz" to 144f, "wdth" to 151f))
            ClockFont.Serif -> FontFamily.Serif
            ClockFont.Mono -> FontFamily.Monospace
            ClockFont.Handwriting -> FontFamily.Cursive
        }
    }
}
