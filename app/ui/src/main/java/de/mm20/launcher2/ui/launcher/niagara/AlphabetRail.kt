package de.mm20.launcher2.ui.launcher.niagara

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.tanh

/** Lo que está pasando con el dedo en el abecedario. Lo leen el abecedario y la lista. */
@Stable
internal class AlphabetState(
    private val scope: CoroutineScope,
    private val spec: AnimationSpec<Float>,
) {
    /** Letra debajo del dedo, o la última si ya se soltó (hasta que termina la animación). */
    var letter by mutableStateOf<String?>(null)
        internal set

    /** Altura del dedo, en píxeles desde arriba de la lista. */
    var fingerY by mutableFloatStateOf(0f)
        internal set

    private val animatable = Animatable(0f)

    /** 0 en reposo, 1 con el dedo apoyado. */
    val amount: Float get() = animatable.value

    internal fun press() {
        scope.launch { animatable.animateTo(1f, spec) }
    }

    internal fun release() {
        scope.launch { animatable.animateTo(0f, spec) }
    }
}

@Composable
internal fun rememberAlphabetState(): AlphabetState {
    val scope = rememberCoroutineScope()
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    return remember(scope, spec) { AlphabetState(scope, spec) }
}

/** Zona que se toca, de ancho. */
internal val AlphabetRailWidth = 40.dp

/** Alto máximo por letra: con pocas letras el abecedario queda abajo, cerca del pulgar. */
private val MaxLetterStep = 24.dp

/**
 * Abecedario al costado de la lista. Al apoyar el dedo, las letras se abren en curva alrededor del
 * pulgar para que no las tape. Si el dedo sale hacia la lista, [onHover] avisa por dónde va, así se
 * puede soltar sobre una app y abrirla.
 */
@Composable
internal fun AlphabetRail(
    state: AlphabetState,
    letters: List<String>,
    current: () -> String?,
    onLeftSide: Boolean,
    canHover: Boolean,
    onLetter: (letter: String, y: Float) -> Unit,
    onHover: (y: Float?) -> Unit,
    onRelease: (launch: Boolean) -> Unit,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val currentOnLetter by rememberUpdatedState(onLetter)
    val currentOnHover by rememberUpdatedState(onHover)
    val currentOnRelease by rememberUpdatedState(onRelease)
    val currentLetter by rememberUpdatedState(current)

    Layout(
        modifier = modifier
            // El lector de pantalla recorre la lista; el abecedario es un atajo para el dedo.
            .clearAndSetSemantics { }
            .pointerInput(letters, onLeftSide, canHover, bottomInset) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val step = letterStep(size.height, letters.size, bottomInset.roundToPx(), MaxLetterStep.roundToPx())
                    val bottom = size.height - bottomInset.toPx()
                    val top = bottom - step * letters.size
                    if (letters.isEmpty() || down.position.y < top - step || down.position.y > bottom + step) {
                        return@awaitEachGesture
                    }
                    down.consume()

                    fun move(y: Float) {
                        val index = ((y - top) / step).toInt().coerceIn(0, letters.lastIndex)
                        state.fingerY = y.coerceIn(top, bottom)
                        if (state.letter != letters[index] || state.amount == 0f) {
                            state.letter = letters[index]
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            currentOnLetter(letters[index], y)
                        }
                    }

                    state.letter = null
                    move(down.position.y)
                    state.press()
                    var hovering = false
                    // Hay que salir bien de las letras para elegir una app: así no se activa sin querer.
                    val enter = 28.dp.toPx()
                    val leave = 8.dp.toPx()
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val away = if (onLeftSide) change.position.x - size.width else -change.position.x
                        hovering = canHover && away > (if (hovering) leave else enter)
                        if (hovering) {
                            currentOnHover(change.position.y)
                        } else {
                            currentOnHover(null)
                            move(change.position.y)
                        }
                        change.consume()
                    }
                    state.release()
                    currentOnRelease(hovering)
                }
            },
        content = {
            val style = MaterialTheme.typography.labelMedium
            val color = MaterialTheme.colorScheme.onBackground
            for (letter in letters) {
                Text(
                    text = letter,
                    style = style,
                    fontWeight = FontWeight(650),
                    color = color,
                )
            }
        },
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(Constraints()) }
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val step = letterStep(height, letters.size, bottomInset.roundToPx(), MaxLetterStep.roundToPx())
        val top = height - bottomInset.toPx() - step * letters.size
        val side = if (onLeftSide) 1f else -1f
        val reach = 62.dp.toPx()
        val spread = 15.dp.toPx()

        layout(width, height) {
            placeables.fastForEachIndexed { i, placeable ->
                val center = top + step * (i + 0.5f)
                placeable.placeWithLayer(
                    x = (width - placeable.width) / 2,
                    y = (center - placeable.height / 2f).toInt(),
                ) {
                    val amount = state.amount
                    val isCurrent = letters[i] == currentLetter()
                    val rest = if (isCurrent) 1f else 0.55f
                    if (amount == 0f) {
                        alpha = rest
                        return@placeWithLayer
                    }
                    // Distancia al dedo, en letras
                    val d = (state.fingerY - center) / step
                    val near = exp(-d * d / 14f)
                    val peak = exp(-d * d / 0.6f)
                    translationX = side * amount * (reach * near + 12.dp.toPx() * peak)
                    translationY = -amount * spread * tanh(d * 1.3f) * exp(-d * d / 22f)
                    val scale = 1f + amount * (2f * peak + 0.25f * near)
                    scaleX = scale
                    scaleY = scale
                    alpha = lerp(rest, lerp(0.5f, 1f, near), amount.coerceIn(0f, 1f))
                }
            }
        }
    }
}

private fun letterStep(height: Int, count: Int, bottomInset: Int, max: Int): Float =
    if (count == 0) 1f else ((height - bottomInset).toFloat() / count).coerceAtMost(max.toFloat())
