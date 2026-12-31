package de.mm20.launcher2.ui.launcher.widgets.weather

import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import de.mm20.launcher2.preferences.MeasurementSystem
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.component.weather.skyColors
import de.mm20.launcher2.ui.utils.formatTemperature
import de.mm20.launcher2.weather.Forecast
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/**
 * La temperatura de las próximas horas como una curva, con la probabilidad de lluvia abajo.
 * Arrastrando el dedo se recorre hora por hora; al soltar vuelve a ahora.
 *
 * @param marked índice de la hora marcada con el punto, o null si no hay ninguna.
 */
@Composable
internal fun WeatherTimeline(
    hours: List<Forecast>,
    marked: Int?,
    startsNow: Boolean,
    twentyFourHours: Boolean,
    measurementSystem: MeasurementSystem,
    onScrub: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (hours.size < 2) return
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val currentOnScrub by rememberUpdatedState(onScrub)

    val ink = MaterialTheme.colorScheme.onSurface
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    val rainColor = skyColors().rain
    val measurer = rememberTextMeasurer()
    val valueStyle = MaterialTheme.typography.labelMedium.copy(color = ink, fontWeight = FontWeight(600))
    val hourStyle = MaterialTheme.typography.labelMedium.copy(color = soft, fontWeight = FontWeight(450))
    val nowLabel = stringResource(R.string.weather_now)

    val ticks = remember(hours) {
        val count = minOf(5, hours.size)
        List(count) { ((hours.lastIndex) * it / (count - 1f)).toInt() }.distinct()
    }
    val temperature = { fc: Forecast ->
        formatTemperature(context, fc.temperature.toFloat(), measurementSystem)
    }
    val valueLabels = remember(hours, measurementSystem, valueStyle) {
        ticks.map { measurer.measure(temperature(hours[it]), valueStyle, softWrap = false) }
    }
    val hourLabels = remember(hours, startsNow, twentyFourHours, hourStyle, nowLabel) {
        val pattern = if (twentyFourHours) "H"
        else DateFormat.getBestDateTimePattern(Locale.getDefault(), "ha")
        ticks.map {
            val text = if (it == 0 && startsNow) nowLabel
            else DateFormat.format(pattern, Date(hours[it].timestamp)).toString()
            measurer.measure(text, hourStyle, softWrap = false)
        }
    }

    // La curva se guarda como alturas de 0 a 1, para poder pasar de un día a otro.
    val shape = remember(hours) { curveOf(hours) }
    var from by remember { mutableStateOf(shape) }
    var to by remember { mutableStateOf(shape) }
    val morph = remember { Animatable(1f) }
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(shape) {
        if (shape === to) return@LaunchedEffect
        val p = morph.value
        from = FloatArray(CurveSteps + 1) { lerp(from[it], to[it], p) }
        morph.snapTo(0f)
        to = shape
        morph.animateTo(1f, spec)
    }

    val description = stringResource(R.string.weather_timeline) + ": " +
            ticks.joinToString { temperature(hours[it]) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(118.dp)
            .semantics { contentDescription = description }
            .pointerInput(hours) {
                fun indexAt(x: Float): Int {
                    val start = hours.first().timestamp
                    val span = max(1L, hours.last().timestamp - start)
                    val time = start + (x / size.width).coerceIn(0f, 1f) * span
                    return hours.indices.minBy { abs(hours[it].timestamp - time) }
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // Apoyar el dedo un instante o moverlo de costado empieza a recorrer; moverlo
                    // hacia arriba o abajo sigue siendo desplazar la pantalla.
                    val grabbed = try {
                        withTimeout(HoldMillis) {
                            awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                                change.consume()
                            }
                        }
                    } catch (_: PointerEventTimeoutCancellationException) {
                        down
                    } ?: return@awaitEachGesture

                    var last = -1
                    fun move(x: Float) {
                        val index = indexAt(x)
                        if (index != last) {
                            last = index
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            currentOnScrub(index)
                        }
                    }
                    try {
                        move(grabbed.position.x)
                        horizontalDrag(grabbed.id) {
                            move(it.position.x)
                            it.consume()
                        }
                    } finally {
                        currentOnScrub(null)
                    }
                }
            }
    ) {
        val inset = 5.dp.toPx()
        val width = size.width - 2 * inset
        val top = 26.dp.toPx()
        val hourLine = size.height - hourLabels.maxOf { it.size.height }
        val bottom = hourLine - 16.dp.toPx()
        val p = morph.value
        fun level(at: Float): Float {
            val pos = at.coerceIn(0f, 1f) * CurveSteps
            val i = pos.toInt().coerceAtMost(CurveSteps - 1)
            return lerp(
                lerp(from[i], to[i], p),
                lerp(from[i + 1], to[i + 1], p),
                pos - i
            )
        }
        fun yOf(at: Float) = lerp(bottom, top, level(at))
        fun fraction(index: Int) = fractionOf(hours, index)

        drawRain(hours, rainColor.copy(alpha = 0.38f), inset, width, hourLine - 6.dp.toPx())

        val path = Path()
        for (i in 0..CurveSteps) {
            val at = i / CurveSteps.toFloat()
            val x = inset + at * width
            if (i == 0) path.moveTo(x, yOf(at)) else path.lineTo(x, yOf(at))
        }
        drawPath(
            path, ink,
            style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        ticks.forEachIndexed { i, tick ->
            val at = fraction(tick)
            val x = inset + at * width
            val value = valueLabels[i]
            // La etiqueta se apoya sobre lo más alto de la curva en todo su ancho.
            val left = placeLabel(x, value, size.width)
            val reach = value.size.width / 2f / width
            val peak = minOf(yOf(at - reach), yOf(at), yOf(at + reach))
            drawText(value, topLeft = Offset(left, peak - value.size.height - 7.dp.toPx()))
            val hour = hourLabels[i]
            drawText(hour, topLeft = Offset(placeLabel(x, hour, size.width), hourLine))
        }

        if (marked != null && marked in hours.indices) {
            val at = fraction(marked)
            val x = inset + at * width
            if (marked != 0 || !startsNow) {
                drawLine(
                    soft.copy(alpha = 0.5f), Offset(x, yOf(at)), Offset(x, hourLine - 6.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            drawCircle(ink, 5.dp.toPx(), Offset(x, yOf(at)))
        }
    }
}

/** Barras de lluvia: más altas cuanto más probable. Por debajo de 20 % no se dibuja nada. */
private fun DrawScope.drawRain(
    hours: List<Forecast>,
    color: androidx.compose.ui.graphics.Color,
    inset: Float,
    width: Float,
    base: Float,
) {
    val maxHeight = 40.dp.toPx()
    val gap = 2.dp.toPx()
    for (i in 0 until hours.lastIndex) {
        val chance = hours[i].rainChance
        if (chance < 20) continue
        val start = inset + fractionOf(hours, i) * width
        val end = inset + fractionOf(hours, i + 1) * width
        val height = maxHeight * chance / 100f
        drawRoundRect(
            color,
            topLeft = Offset(start + gap / 2, base - height),
            size = Size((end - start - gap).coerceAtLeast(1f), height),
            cornerRadius = CornerRadius(2.dp.toPx()),
        )
    }
}

/** Centrada en [x], pero sin salirse de los bordes. */
private fun placeLabel(x: Float, label: TextLayoutResult, width: Float): Float {
    val room = (width - label.size.width).coerceAtLeast(0f)
    return (x - label.size.width / 2f).coerceIn(0f, room)
}

private fun fractionOf(hours: List<Forecast>, index: Int): Float {
    val start = hours.first().timestamp
    val span = max(1L, hours.last().timestamp - start)
    return (hours[index].timestamp - start) / span.toFloat()
}

/** Muestras parejas de una curva suave que pasa por todas las horas sin inventar picos. */
private fun curveOf(hours: List<Forecast>): FloatArray {
    val n = hours.size
    val xs = FloatArray(n) { fractionOf(hours, it) }
    val low = hours.minOf { it.temperature }
    val high = hours.maxOf { it.temperature }
    // Con menos de 4 grados de diferencia la curva queda casi plana, como corresponde.
    val range = max(4.0, high - low)
    val base = low - (range - (high - low)) / 2
    val ys = FloatArray(n) { ((hours[it].temperature - base) / range).toFloat() }

    val slopes = FloatArray(n - 1) {
        (ys[it + 1] - ys[it]) / (xs[it + 1] - xs[it]).coerceAtLeast(1e-6f)
    }
    val tangents = FloatArray(n) {
        when {
            it == 0 -> slopes.first()
            it == n - 1 -> slopes.last()
            slopes[it - 1] * slopes[it] <= 0f -> 0f
            else -> 2f * slopes[it - 1] * slopes[it] / (slopes[it - 1] + slopes[it])
        }
    }
    var seg = 0
    return FloatArray(CurveSteps + 1) { step ->
        val x = step / CurveSteps.toFloat()
        while (seg < n - 2 && x > xs[seg + 1]) seg++
        val h = (xs[seg + 1] - xs[seg]).coerceAtLeast(1e-6f)
        val t = ((x - xs[seg]) / h).coerceIn(0f, 1f)
        val t2 = t * t
        val t3 = t2 * t
        (2 * t3 - 3 * t2 + 1) * ys[seg] + (t3 - 2 * t2 + t) * h * tangents[seg] +
                (-2 * t3 + 3 * t2) * ys[seg + 1] + (t3 - t2) * h * tangents[seg + 1]
    }
}

/** Probabilidad de lluvia de 0 a 100; si el proveedor solo da milímetros, se deduce de ahí. */
internal val Forecast.rainChance: Int
    get() = precipProbability ?: if ((precipitation ?: 0.0) >= 0.2) 80 else 0

private const val CurveSteps = 72
private const val HoldMillis = 160L
