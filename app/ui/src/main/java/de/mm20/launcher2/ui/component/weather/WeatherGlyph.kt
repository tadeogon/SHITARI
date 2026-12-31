package de.mm20.launcher2.ui.component.weather

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import de.mm20.launcher2.ui.locals.LocalDarkTheme
import de.mm20.launcher2.weather.Forecast
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Los colores del cielo. No salen del tema: el sol es amarillo y la lluvia azul en todos. */
@Immutable
data class SkyColors(
    val sun: Color,
    val moon: Color,
    val cloud: Color,
    val cloudBack: Color,
    val rain: Color,
    val snow: Color,
    val hot: Color,
)

private val SkyDark = SkyColors(
    sun = Color(0xFFFFC53D),
    moon = Color(0xFFF3E3B3),
    cloud = Color(0xFFDCD8D2),
    cloudBack = Color(0xFF8C8881),
    rain = Color(0xFF7FB2FF),
    snow = Color(0xFFE6EEF8),
    hot = Color(0xFFFF7A45),
)

private val SkyLight = SkyColors(
    sun = Color(0xFFF2A100),
    moon = Color(0xFFC79A2E),
    cloud = Color(0xFF9A958E),
    cloudBack = Color(0xFFC9C5BF),
    rain = Color(0xFF2F78DB),
    snow = Color(0xFF7FA6D1),
    hot = Color(0xFFE2541B),
)

@Composable
fun skyColors(): SkyColors = if (LocalDarkTheme.current) SkyDark else SkyLight

/**
 * Dibujo del estado del tiempo, hecho con formas planas en una grilla de 24. Donde dos formas se
 * tocan queda un corte transparente, así se leen separadas sobre cualquier fondo.
 */
@Composable
fun WeatherGlyph(
    icon: Int,
    night: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    colors: SkyColors = skyColors(),
) {
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        scale(this.size.minDimension / 24f, pivot = Offset.Zero) {
            drawSky(icon, night, colors)
        }
    }
}

private fun DrawScope.drawSky(icon: Int, night: Boolean, c: SkyColors) {
    when (icon) {
        Forecast.CLEAR -> star(night, c)

        Forecast.EXTREME_HEAT -> sun(Offset(12f, 12f), 5.4f, c.hot)

        Forecast.PARTLY_CLOUDY, Forecast.MOSTLY_CLOUDY, Forecast.BROKEN_CLOUDS -> {
            if (night) translate(5.2f, -3.6f) { moon(c, 0.78f) }
            else sun(Offset(16.2f, 8f), 4.1f, c.sun)
            translate(-1.2f, 1.8f) { cloud(c.cloud, cut = true) }
        }

        Forecast.HAZE -> {
            star(night, c)
            bars(c.cloudBack, 16.2f to (3.5f to 20.5f), 19.8f to (6.5f to 17.5f), cut = true)
        }

        Forecast.FOG -> {
            translate(0f, -4.2f) { cloud(c.cloud) }
            bars(c.cloudBack, 17.4f to (4f to 20f), 21f to (7f to 17f))
        }

        Forecast.LIGHT_RAIN -> {
            translate(0f, -3.4f) { cloud(c.cloud) }
            drops(c.rain, 9f to 2.2f, 14.6f to 2.2f)
        }

        Forecast.RAIN -> {
            translate(0f, -3.4f) { cloud(c.cloud) }
            drops(c.rain, 7.6f to 3f, 12.2f to 3f, 16.8f to 3f)
        }

        Forecast.HEAVY_RAIN -> {
            cloudPair(c, -3.4f)
            drops(c.rain, 7f to 4f, 10.8f to 4f, 14.6f to 4f, 18.4f to 4f)
        }

        Forecast.THUNDER, Forecast.HEAVY_THUNDERSTORM -> {
            cloudPair(c, -3.4f)
            bolt(c.sun)
        }

        Forecast.THUNDERSTORM, Forecast.HEAVY_THUNDERSTORM_WITH_RAIN -> {
            cloudPair(c, -3.4f)
            drops(c.rain, 6.8f to 3f, 18.2f to 3f)
            bolt(c.sun)
        }

        Forecast.SNOW -> {
            translate(0f, -3.4f) { cloud(c.cloud) }
            dots(c.snow, 1.25f, listOf(Offset(7.6f, 18.4f), Offset(12.2f, 21f), Offset(16.8f, 18.4f)))
        }

        Forecast.SLEET -> {
            translate(0f, -3.4f) { cloud(c.cloud) }
            drops(c.rain, 8f to 3f, 17f to 3f)
            dots(c.snow, 1.25f, listOf(Offset(12f, 20f)))
        }

        Forecast.HAIL -> {
            translate(0f, -3.4f) { cloud(c.cloud) }
            dots(c.snow, 1.6f, listOf(Offset(7.6f, 18.6f), Offset(12.2f, 21f), Offset(16.8f, 18.6f)))
        }

        Forecast.WIND, Forecast.STORM -> wind(c.cloud)

        Forecast.EXTREME_COLD -> flake(c.snow)

        else -> cloudPair(c, 0f)
    }
}

private fun DrawScope.star(night: Boolean, c: SkyColors) {
    if (night) moon(c, 1f) else sun(Offset(12f, 12f), 5f, c.sun)
}

private fun DrawScope.sun(center: Offset, radius: Float, color: Color) {
    drawCircle(color, radius, center)
    for (i in 0 until 8) {
        val a = i * PI / 4
        val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
        drawLine(
            color,
            center + dir * (radius + 2.5f),
            center + dir * (radius + 4.3f),
            strokeWidth = 1.9f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.moon(c: SkyColors, size: Float) {
    scale(size, pivot = Offset(12f, 12f)) { drawPath(MoonPath, c.moon) }
}

private fun DrawScope.cloud(color: Color, cut: Boolean = false) {
    if (cut) {
        drawPath(
            CloudPath, Color.Black,
            style = Stroke(width = 2.6f, join = StrokeJoin.Round),
            blendMode = BlendMode.Clear,
        )
    }
    drawPath(CloudPath, color)
}

private fun DrawScope.cloudPair(c: SkyColors, dy: Float) {
    translate(4.6f, dy - 2.2f) {
        scale(0.82f, pivot = Offset(12f, 12f)) { drawPath(CloudPath, c.cloudBack) }
    }
    translate(-1f, dy + 0.8f) { cloud(c.cloud, cut = true) }
}

/** Gotas inclinadas: posición y largo de cada una. */
private fun DrawScope.drops(color: Color, vararg drops: Pair<Float, Float>) {
    for ((x, length) in drops) {
        drawLine(
            color,
            Offset(x, 17.8f),
            Offset(x - length * 0.36f, 17.8f + length),
            strokeWidth = 1.9f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.dots(color: Color, radius: Float, at: List<Offset>) {
    for (p in at) drawCircle(color, radius, p)
}

private fun DrawScope.bars(
    color: Color,
    vararg bars: Pair<Float, Pair<Float, Float>>,
    cut: Boolean = false,
) {
    for ((y, span) in bars) {
        val from = Offset(span.first, y)
        val to = Offset(span.second, y)
        if (cut) {
            drawLine(Color.Black, from, to, 4.6f, StrokeCap.Round, blendMode = BlendMode.Clear)
        }
        drawLine(color, from, to, 2f, StrokeCap.Round)
    }
}

private fun DrawScope.bolt(color: Color) {
    drawPath(
        BoltPath, Color.Black,
        style = Stroke(width = 2.4f, join = StrokeJoin.Round),
        blendMode = BlendMode.Clear,
    )
    drawPath(BoltPath, color)
    drawPath(BoltPath, color, style = Stroke(width = 0.8f, join = StrokeJoin.Round))
}

private fun DrawScope.wind(color: Color) {
    val stroke = Stroke(width = 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(WindPath, color, style = stroke)
}

private fun DrawScope.flake(color: Color) {
    val center = Offset(12f, 12f)
    for (i in 0 until 6) {
        val a = i * PI / 3 + PI / 2
        val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
        drawLine(color, center, center + dir * 9f, 1.9f, StrokeCap.Round)
        for (side in listOf(-1, 1)) {
            val b = a + side * PI / 4
            val branch = Offset(cos(b).toFloat(), sin(b).toFloat())
            val from = center + dir * 5.4f
            drawLine(color, from, from + branch * 2.8f, 1.7f, StrokeCap.Round)
        }
    }
}

private fun circle(x: Float, y: Float, r: Float) = Path().apply {
    addOval(Rect(center = Offset(x, y), radius = r))
}

private val CloudPath: Path by lazy {
    val base = Path().apply {
        addRoundRect(RoundRect(2.8f, 11.6f, 21.2f, 19.2f, CornerRadius(3.8f)))
    }
    listOf(circle(10f, 10.9f, 5.4f), circle(15.8f, 13.3f, 4.1f)).fold(base) { all, part ->
        Path().apply { op(all, part, PathOperation.Union) }
    }
}

private val MoonPath: Path by lazy {
    Path().apply { op(circle(11.6f, 12.4f, 8.2f), circle(16.4f, 8.6f, 7f), PathOperation.Difference) }
}

private val BoltPath: Path by lazy {
    Path().apply {
        moveTo(13.4f, 12.6f)
        lineTo(9.2f, 18.2f)
        lineTo(12f, 18.2f)
        lineTo(10.8f, 22.6f)
        lineTo(15.4f, 16.6f)
        lineTo(12.5f, 16.6f)
        close()
    }
}

private val WindPath: Path by lazy {
    Path().apply {
        moveTo(3f, 9f)
        lineTo(13f, 9f)
        cubicTo(16.6f, 9f, 16.6f, 3.8f, 13.2f, 3.8f)
        cubicTo(11.9f, 3.8f, 11f, 4.6f, 10.8f, 5.6f)
        moveTo(3f, 13f)
        lineTo(18f, 13f)
        cubicTo(21.8f, 13f, 21.8f, 7.6f, 18.4f, 7.6f)
        moveTo(5.5f, 17f)
        lineTo(13.4f, 17f)
        cubicTo(16.6f, 17f, 16.6f, 21.4f, 13.6f, 21.4f)
        cubicTo(12.6f, 21.4f, 11.9f, 20.8f, 11.7f, 20f)
    }
}
