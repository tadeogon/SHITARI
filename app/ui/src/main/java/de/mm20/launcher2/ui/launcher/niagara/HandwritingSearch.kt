package de.mm20.launcher2.ui.launcher.niagara

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mm20.launcher2.ui.R
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Panel para buscar apps dibujando letras con el dedo. Cada letra se reconoce
 * cuando dejás de dibujar un momento, y se suma a la búsqueda.
 */
@Composable
fun HandwritingPad(
    query: String,
    onLetter: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    // Cambia cada vez que se termina un trazo, para reiniciar la espera
    var strokeCounter by remember { mutableIntStateOf(0) }
    val currentOnLetter by rememberUpdatedState(onLetter)

    LaunchedEffect(strokeCounter) {
        if (strokes.isEmpty()) return@LaunchedEffect
        delay(650)
        val letter = LetterRecognizer.recognize(strokes.toList())
        strokes.clear()
        if (letter != null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            currentOnLetter(letter)
        }
    }

    val inkColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = query.ifEmpty { stringResource(R.string.niagara_draw_hint) },
                fontSize = if (query.isEmpty()) 15.sp else 26.sp,
                fontWeight = if (query.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                color = if (query.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
            )
            IconButton(onClick = onBackspace, enabled = query.isNotEmpty()) {
                Icon(
                    painterResource(R.drawable.shitari_backspace_24px),
                    contentDescription = stringResource(R.string.action_clear),
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    painterResource(R.drawable.close_24px),
                    contentDescription = stringResource(R.string.niagara_close),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        val points = mutableListOf(down.position)
                        current = points.toList()
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            points += change.position
                            current = points.toList()
                            change.consume()
                        }
                        if (points.size > 1) {
                            strokes += points.toList()
                        } else {
                            // Un toque solo cuenta como un punto chiquito
                            strokes += listOf(points[0], points[0] + Offset(1f, 1f))
                        }
                        current = emptyList()
                        strokeCounter++
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (strokes.isEmpty() && current.isEmpty()) {
                Text(
                    text = "A  B  C",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val style = Stroke(
                    width = 8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                for (stroke in strokes + listOf(current)) {
                    if (stroke.size < 2) continue
                    val path = Path().apply {
                        moveTo(stroke[0].x, stroke[0].y)
                        for (i in 1 until stroke.size) lineTo(stroke[i].x, stroke[i].y)
                    }
                    drawPath(path, inkColor, style = style)
                }
            }
        }
    }
}

/**
 * Reconocedor de letras mayúsculas basado en el algoritmo $P (nube de puntos).
 * No importa el orden ni la dirección de los trazos.
 */
internal object LetterRecognizer {
    private const val N = 32

    private data class Pt(val x: Float, val y: Float, val stroke: Int)

    private class Template(val letter: Char, val points: List<Pt>)

    private fun circle(cx: Float = 0.5f, cy: Float = 0.5f, r: Float = 0.5f): List<Pair<Float, Float>> =
        (0..16).map {
            val a = it / 16.0 * 2 * Math.PI - Math.PI / 2
            (cx + r * kotlin.math.cos(a)).toFloat() to (cy + r * kotlin.math.sin(a)).toFloat()
        }

    private val definitions: List<Pair<Char, List<List<Pair<Float, Float>>>>> = listOf(
        'A' to listOf(listOf(0f to 1f, 0.5f to 0f, 1f to 1f), listOf(0.25f to 0.55f, 0.75f to 0.55f)),
        'A' to listOf(listOf(0f to 1f, 0.5f to 0f, 1f to 1f)),
        'B' to listOf(
            listOf(0f to 0f, 0f to 1f),
            listOf(0f to 0f, 0.6f to 0f, 0.8f to 0.1f, 0.8f to 0.4f, 0.6f to 0.5f, 0f to 0.5f),
            listOf(0.6f to 0.5f, 0.9f to 0.6f, 0.9f to 0.9f, 0.6f to 1f, 0f to 1f),
        ),
        'C' to listOf(listOf(0.9f to 0.15f, 0.7f to 0f, 0.3f to 0f, 0.05f to 0.25f, 0f to 0.5f, 0.05f to 0.75f, 0.3f to 1f, 0.7f to 1f, 0.9f to 0.85f)),
        'D' to listOf(listOf(0f to 0f, 0f to 1f), listOf(0f to 0f, 0.5f to 0f, 0.9f to 0.3f, 0.9f to 0.7f, 0.5f to 1f, 0f to 1f)),
        'E' to listOf(listOf(0.9f to 0f, 0f to 0f, 0f to 1f, 0.9f to 1f), listOf(0f to 0.5f, 0.7f to 0.5f)),
        'F' to listOf(listOf(0.9f to 0f, 0f to 0f, 0f to 1f), listOf(0f to 0.5f, 0.7f to 0.5f)),
        'G' to listOf(listOf(0.9f to 0.15f, 0.7f to 0f, 0.3f to 0f, 0.05f to 0.25f, 0f to 0.5f, 0.05f to 0.75f, 0.3f to 1f, 0.7f to 1f, 0.95f to 0.8f, 0.95f to 0.55f, 0.55f to 0.55f)),
        'H' to listOf(listOf(0f to 0f, 0f to 1f), listOf(1f to 0f, 1f to 1f), listOf(0f to 0.5f, 1f to 0.5f)),
        'I' to listOf(listOf(0.5f to 0f, 0.5f to 1f)),
        'J' to listOf(listOf(0.8f to 0f, 0.8f to 0.75f, 0.6f to 1f, 0.3f to 1f, 0.1f to 0.8f)),
        'K' to listOf(listOf(0f to 0f, 0f to 1f), listOf(0.9f to 0f, 0f to 0.55f, 0.9f to 1f)),
        'L' to listOf(listOf(0f to 0f, 0f to 1f, 0.8f to 1f)),
        'M' to listOf(listOf(0f to 1f, 0f to 0f, 0.5f to 0.6f, 1f to 0f, 1f to 1f)),
        'N' to listOf(listOf(0f to 1f, 0f to 0f, 1f to 1f, 1f to 0f)),
        'O' to listOf(circle()),
        'P' to listOf(listOf(0f to 0f, 0f to 1f), listOf(0f to 0f, 0.6f to 0f, 0.85f to 0.15f, 0.85f to 0.35f, 0.6f to 0.5f, 0f to 0.5f)),
        'Q' to listOf(circle(), listOf(0.6f to 0.7f, 1f to 1.05f)),
        'R' to listOf(
            listOf(0f to 0f, 0f to 1f),
            listOf(0f to 0f, 0.6f to 0f, 0.85f to 0.15f, 0.85f to 0.35f, 0.6f to 0.5f, 0f to 0.5f),
            listOf(0.4f to 0.5f, 0.9f to 1f),
        ),
        'S' to listOf(listOf(0.9f to 0.1f, 0.6f to 0f, 0.3f to 0f, 0.05f to 0.15f, 0.1f to 0.4f, 0.5f to 0.5f, 0.9f to 0.6f, 0.95f to 0.85f, 0.7f to 1f, 0.3f to 1f, 0.05f to 0.9f)),
        'T' to listOf(listOf(0f to 0f, 1f to 0f), listOf(0.5f to 0f, 0.5f to 1f)),
        'U' to listOf(listOf(0f to 0f, 0f to 0.7f, 0.2f to 0.95f, 0.5f to 1f, 0.8f to 0.95f, 1f to 0.7f, 1f to 0f)),
        'V' to listOf(listOf(0f to 0f, 0.5f to 1f, 1f to 0f)),
        'W' to listOf(listOf(0f to 0f, 0.25f to 1f, 0.5f to 0.4f, 0.75f to 1f, 1f to 0f)),
        'X' to listOf(listOf(0f to 0f, 1f to 1f), listOf(1f to 0f, 0f to 1f)),
        'Y' to listOf(listOf(0f to 0f, 0.5f to 0.5f, 1f to 0f), listOf(0.5f to 0.5f, 0.5f to 1f)),
        'Z' to listOf(listOf(0f to 0f, 1f to 0f, 0f to 1f, 1f to 1f)),
    )

    private val templates: List<Template> by lazy {
        definitions.map { (letter, strokes) ->
            val raw = strokes.flatMapIndexed { i, s -> s.map { Pt(it.first, it.second, i) } }
            Template(letter, normalize(densify(raw)))
        }
    }

    fun recognize(strokes: List<List<Offset>>): Char? {
        val raw = strokes.flatMapIndexed { i, s -> s.map { Pt(it.x, it.y, i) } }
        if (raw.size < 2) return null
        val candidate = normalize(raw)
        var best: Char? = null
        var bestScore = Float.MAX_VALUE
        for (t in templates) {
            val d = cloudDistance(candidate, t.points)
            if (d < bestScore) {
                bestScore = d
                best = t.letter
            }
        }
        return best
    }

    /** Agrega puntos intermedios a las plantillas (que solo tienen las esquinas). */
    private fun densify(points: List<Pt>): List<Pt> {
        val out = mutableListOf<Pt>()
        for (i in points.indices) {
            val p = points[i]
            if (i > 0 && points[i - 1].stroke == p.stroke) {
                val q = points[i - 1]
                for (k in 1..9) {
                    val t = k / 10f
                    out += Pt(q.x + (p.x - q.x) * t, q.y + (p.y - q.y) * t, p.stroke)
                }
            }
            out += p
        }
        return out
    }

    private fun normalize(points: List<Pt>): List<Pt> {
        return translateToOrigin(scale(resample(points, N)))
    }

    private fun resample(points: List<Pt>, n: Int): List<Pt> {
        val interval = pathLength(points) / (n - 1)
        if (interval <= 0f) return List(n) { points.first() }
        var d = 0f
        val src = points.toMutableList()
        val out = mutableListOf(src[0])
        var i = 1
        while (i < src.size) {
            val a = src[i - 1]
            val b = src[i]
            if (a.stroke == b.stroke) {
                val dist = distance(a, b)
                if (d + dist >= interval && dist > 0f) {
                    val t = (interval - d) / dist
                    val q = Pt(a.x + t * (b.x - a.x), a.y + t * (b.y - a.y), a.stroke)
                    out += q
                    src.add(i, q)
                    d = 0f
                } else {
                    d += dist
                }
            }
            i++
        }
        while (out.size < n) out += src.last()
        return out.take(n)
    }

    private fun scale(points: List<Pt>): List<Pt> {
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (p in points) {
            minX = min(minX, p.x); minY = min(minY, p.y)
            maxX = max(maxX, p.x); maxY = max(maxY, p.y)
        }
        var width = (maxX - minX).coerceAtLeast(0.0001f)
        var height = (maxY - minY).coerceAtLeast(0.0001f)
        // Ancho y alto por separado: a mano salen letras más altas que anchas, y con una
        // sola escala una M angosta terminaba pareciéndose más a una R. Los trazos muy
        // finos (la I) sí conservan su forma, si no el temblor del pulso los ensancharía.
        if (min(width, height) < max(width, height) * 0.3f) {
            width = max(width, height)
            height = width
        }
        return points.map { Pt((it.x - minX) / width, (it.y - minY) / height, it.stroke) }
    }

    private fun translateToOrigin(points: List<Pt>): List<Pt> {
        val cx = points.map { it.x }.average().toFloat()
        val cy = points.map { it.y }.average().toFloat()
        return points.map { Pt(it.x - cx, it.y - cy, it.stroke) }
    }

    private fun cloudDistance(a: List<Pt>, b: List<Pt>): Float {
        val n = min(a.size, b.size)
        val step = max(1, sqrt(n.toFloat()).toInt())
        var best = Float.MAX_VALUE
        var i = 0
        while (i < n) {
            best = min(best, min(cloudMatch(a, b, i), cloudMatch(b, a, i)))
            i += step
        }
        return best
    }

    private fun cloudMatch(a: List<Pt>, b: List<Pt>, start: Int): Float {
        val n = min(a.size, b.size)
        val matched = BooleanArray(n)
        var sum = 0f
        var i = start
        do {
            var minD = Float.MAX_VALUE
            var index = -1
            for (j in 0 until n) {
                if (!matched[j]) {
                    val d = distance(a[i], b[j])
                    if (d < minD) {
                        minD = d
                        index = j
                    }
                }
            }
            if (index >= 0) matched[index] = true
            val weight = 1f - ((i - start + n) % n).toFloat() / n
            sum += weight * minD
            i = (i + 1) % n
        } while (i != start)
        return sum
    }

    private fun pathLength(points: List<Pt>): Float {
        var d = 0f
        for (i in 1 until points.size) {
            if (points[i].stroke == points[i - 1].stroke) d += distance(points[i - 1], points[i])
        }
        return d
    }

    private fun distance(a: Pt, b: Pt): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }
}
