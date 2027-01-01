package de.mm20.launcher2.ui.component

import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.ResourceFont
import androidx.core.content.res.ResourcesCompat
import de.mm20.launcher2.ui.R

/**
 * Un renglón centrado que, si no entra, angosta la letra antes de cortar el texto: "Solari
 * Propiedades" se lee entero en vez de "Solari Propie…". Solo funciona con la letra de SHITARI, que
 * es variable; ver [canFitLabels].
 */
@Composable
fun FittedLabel(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val typeface = remember { ResourcesCompat.getFont(context, R.font.google_sans_flex) }
    val height = with(density) {
        val line = style.lineHeight
        when {
            line.isSp -> line.toDp()
            line.isEm -> style.fontSize.toDp() * line.value
            else -> style.fontSize.toDp() * 1.25f
        }
    }
    Spacer(
        modifier
            .height(height)
            .semantics { this.text = AnnotatedString(text) }
            .drawWithCache {
                val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG or TextPaint.SUBPIXEL_TEXT_FLAG)
                paint.typeface = typeface
                paint.textSize = style.fontSize.toPx()
                paint.color = color.toArgb()
                val weight = style.fontWeight?.weight ?: 400
                fun widthAt(wdth: Float): Float {
                    paint.fontVariationSettings =
                        "'wdth' $wdth, 'wght' $weight, 'opsz' ${style.fontSize.value}"
                    return paint.measureText(text)
                }

                var shown = text
                var width = widthAt(FullWidth)
                if (width > size.width) {
                    val narrowest = widthAt(NarrowWidth)
                    if (narrowest >= size.width) {
                        shown = TextUtils.ellipsize(
                            text, paint, size.width, TextUtils.TruncateAt.END
                        ).toString()
                        width = paint.measureText(shown)
                    } else {
                        // El ancho crece parejo con el eje, así que alcanza con una regla de tres
                        // y un ajuste fino.
                        var wdth = NarrowWidth + (FullWidth - NarrowWidth) *
                                (size.width - narrowest) / (width - narrowest)
                        width = widthAt(wdth)
                        while (width > size.width && wdth > NarrowWidth) {
                            wdth = (wdth - 1.5f).coerceAtLeast(NarrowWidth)
                            width = widthAt(wdth)
                        }
                    }
                }
                val x = (size.width - width) / 2f
                val metrics = paint.fontMetrics
                val y = (size.height - metrics.ascent - metrics.descent) / 2f
                onDrawBehind {
                    drawIntoCanvas { it.nativeCanvas.drawText(shown, x, y, paint) }
                }
            }
    )
}

/** Si la letra elegida en el tema es la variable de SHITARI, la única que se puede angostar. */
val TextStyle.canFitLabels: Boolean
    get() = ((fontFamily as? FontListFontFamily)?.fonts?.firstOrNull() as? ResourceFont)
        ?.resId == R.font.google_sans_flex

private const val FullWidth = 100f
private const val NarrowWidth = 66f
