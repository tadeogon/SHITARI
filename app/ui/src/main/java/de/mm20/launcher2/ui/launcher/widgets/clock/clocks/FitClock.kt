package de.mm20.launcher2.ui.launcher.widgets.clock.clocks

import android.content.Context
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.core.content.res.ResourcesCompat
import de.mm20.launcher2.preferences.ClockFont
import de.mm20.launcher2.ui.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Cómo se dibuja la letra de un renglón a medida. */
internal data class FitStyle(
    val font: ClockFont,
    val weight: Int,
    val italic: Boolean,
    val outlined: Boolean,
)

/**
 * Un renglón a medida.
 *
 * @param em tamaño de letra en proporción al ancho disponible, o null para que salga del texto.
 * @param softFrom desde qué letra se dibuja más suave (los minutos, por ejemplo).
 * @param suffix texto chico arriba a la derecha (segundos, a. m./p. m.).
 */
internal data class FitLine(
    val text: String,
    val em: Float?,
    val softFrom: Int = Int.MAX_VALUE,
    val suffix: String? = null,
)

/**
 * Renglones de texto que ocupan todos el mismo ancho, de borde a borde. En lugar de achicar o
 * separar las letras, usa la fuente variable: "11:11" se escribe con números más anchos que
 * "20:47" y los dos terminan justo en el margen.
 */
@Composable
internal fun FitText(
    lines: List<FitLine>,
    style: FitStyle,
    color: Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description }
    ) {
        val measure = maxWidth.coerceAtMost(MaxMeasure)
        val widthPx = with(density) { measure.toPx() }
        Column(
            modifier = Modifier.width(measure),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            for (line in lines) {
                val fitted = remember(line, style, widthPx) {
                    FittedLine.of(context, line, style, widthPx)
                }
                FitTextLine(fitted, color)
            }
        }
    }
}

@Composable
private fun FitTextLine(line: FittedLine, color: Color) {
    var from by remember { mutableStateOf<FittedLine?>(null) }
    var to by remember { mutableStateOf(line) }
    val progress = remember { Animatable(1f) }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()

    LaunchedEffect(line) {
        if (line.sameTextAs(to)) {
            from = null
            to = line
            return@LaunchedEffect
        }
        from = to
        progress.snapTo(0f)
        to = line
        progress.animateTo(1f, spec)
        from = null
    }

    val height = with(LocalDensity.current) { to.height.toDp() }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
    ) {
        drawIntoCanvas {
            to.draw(it.nativeCanvas, color.toArgb(), from, progress.value)
        }
    }
}

/** Un renglón ya medido: con qué ancho de letra entra justo y dónde va cada una. */
internal class FittedLine private constructor(
    private val line: FitLine,
    private val style: FitStyle,
    private val paint: Paint,
    private val size: Float,
    private val wdth: Float,
    private val xs: FloatArray,
    private val suffixX: Float,
    val height: Int,
    private val outline: Path?,
) {
    fun sameTextAs(other: FittedLine) = line.text == other.line.text

    /**
     * Dibuja el renglón. Con [from] y un [progress] menor a 1 pasa de un texto al otro: las letras
     * iguales se corren y cambian de ancho, y las que cambian se reemplazan en su lugar.
     */
    fun draw(canvas: android.graphics.Canvas, color: Int, from: FittedLine?, progress: Float) {
        val p = if (from == null) 1f else progress
        val baseAlpha = color ushr 24
        paint.color = color
        paint.textSize = size

        if (outline != null) {
            paint.style = Paint.Style.STROKE
            if (from?.outline != null && p < 1f) {
                paint.alpha = (baseAlpha * (1f - p).coerceIn(0f, 1f)).roundToInt()
                canvas.drawPath(from.outline, paint)
            }
            paint.alpha = (baseAlpha * p.coerceIn(0f, 1f)).roundToInt()
            canvas.drawPath(outline, paint)
            paint.style = Paint.Style.FILL
        } else if (from != null && from.xs.size == xs.size && p != 1f) {
            applyVariation(paint, style, lerp(from.wdth, wdth, p))
            for (i in line.text.indices) {
                val x = lerp(from.xs[i], xs[i], p)
                val soft = softness(i)
                if (from.line.text[i] == line.text[i]) {
                    paint.alpha = (baseAlpha * soft).roundToInt()
                    canvas.drawText(line.text, i, i + 1, x, height.toFloat(), paint)
                } else {
                    val shift = height * 0.16f
                    val a = p.coerceIn(0f, 1f)
                    paint.alpha = (baseAlpha * soft * (1f - a)).roundToInt()
                    canvas.drawText(from.line.text, i, i + 1, x, height - shift * a, paint)
                    paint.alpha = (baseAlpha * soft * a).roundToInt()
                    canvas.drawText(line.text, i, i + 1, x, height + shift * (1f - a), paint)
                }
            }
        } else {
            applyVariation(paint, style, wdth)
            for (i in line.text.indices) {
                paint.alpha = (baseAlpha * softness(i) * p.coerceIn(0f, 1f)).roundToInt()
                canvas.drawText(line.text, i, i + 1, xs[i], height.toFloat(), paint)
            }
        }

        if (line.suffix != null) {
            paint.textSize = size * SuffixScale
            applyVariation(paint, style, 100f, opsz = 24f)
            paint.alpha = (baseAlpha * SoftAlpha).roundToInt()
            canvas.drawText(line.suffix, suffixX, height * SuffixScale, paint)
        }
    }

    private fun softness(index: Int) = if (index >= line.softFrom) SoftAlpha else 1f

    companion object {
        fun of(context: Context, line: FitLine, style: FitStyle, width: Float): FittedLine {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                typeface = typefaceOf(context, style)
                strokeWidth = context.resources.displayMetrics.density * 2f
                strokeJoin = Paint.Join.ROUND
            }
            val variable = style.font.isFlex
            val bounds = Rect()

            // Tamaño: fijo en proporción al ancho, o el que hace entrar el texto con la letra normal.
            val size = if (variable && line.em != null) {
                width * line.em
            } else {
                paint.textSize = 100f
                applyVariation(paint, style, 100f)
                paint.getTextBounds(line.text, 0, line.text.length, bounds)
                val natural = 100f * width / max(1, bounds.width())
                if (line.em != null) natural else min(natural, width * 0.19f)
            }

            var measure = width
            var suffixX = 0f
            if (line.suffix != null) {
                paint.textSize = size * SuffixScale
                applyVariation(paint, style, 100f, opsz = 24f)
                val suffixWidth = paint.measureText(line.suffix)
                suffixX = width - suffixWidth
                measure -= suffixWidth + size * 0.06f
            }

            paint.textSize = size
            fun ink(wdth: Float): Int {
                applyVariation(paint, style, wdth)
                paint.getTextBounds(line.text, 0, line.text.length, bounds)
                return bounds.width()
            }

            var wdth = 100f
            if (variable) {
                var lo = MinWidth
                var hi = MaxWidth
                repeat(12) {
                    wdth = (lo + hi) / 2f
                    if (ink(wdth) > measure) hi = wdth else lo = wdth
                }
                wdth = lo
            }
            val inkWidth = ink(wdth)
            val left = bounds.left

            // Si ni con la letra más ancha alcanza, lo que falta se reparte entre las letras.
            val n = line.text.length
            val gap = if (n > 1) ((measure - inkWidth) / (n - 1)).coerceAtLeast(0f) else 0f
            val advances = FloatArray(n)
            paint.getTextWidths(line.text, advances)
            val xs = FloatArray(n)
            var x = -left.toFloat()
            for (i in 0 until n) {
                xs[i] = x
                x += advances[i] + gap
            }

            paint.getTextBounds("H", 0, 1, bounds)
            val height = bounds.height()

            val outline = if (style.outlined) {
                Path().also { all ->
                    val glyph = Path()
                    for (i in 0 until n) {
                        glyph.reset()
                        paint.getTextPath(line.text, i, i + 1, xs[i], height.toFloat(), glyph)
                        // La fuente superpone trazos; al unirlos queda solo el contorno de afuera.
                        glyph.op(glyph, Path.Op.UNION)
                        all.addPath(glyph)
                    }
                }
            } else null

            return FittedLine(line, style, paint, size, wdth, xs, suffixX, height, outline)
        }
    }
}

private val MaxMeasure = 440.dp
private const val MinWidth = 25f
private const val MaxWidth = 151f
private const val SoftAlpha = 0.55f
private const val SuffixScale = 0.2f

private val ClockFont.isFlex: Boolean
    get() = this != ClockFont.Serif && this != ClockFont.Mono && this != ClockFont.Handwriting

private fun typefaceOf(context: Context, style: FitStyle): Typeface? = when (style.font) {
    ClockFont.Serif -> Typeface.SERIF
    ClockFont.Mono -> Typeface.MONOSPACE
    ClockFont.Handwriting -> Typeface.create("cursive", Typeface.NORMAL)
    else -> ResourcesCompat.getFont(context, R.font.google_sans_flex)
}

private fun applyVariation(paint: Paint, style: FitStyle, wdth: Float, opsz: Float = 144f) {
    if (!style.font.isFlex) return
    val rond = if (style.font == ClockFont.Rounded) 100 else 0
    val slnt = if (style.italic) -10 else 0
    paint.fontVariationSettings =
        "'wdth' $wdth, 'wght' ${style.weight.coerceIn(1, 1000)}, 'ROND' $rond, 'slnt' $slnt, 'opsz' $opsz"
}
