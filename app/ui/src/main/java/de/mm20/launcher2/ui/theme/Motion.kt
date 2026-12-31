package de.mm20.launcher2.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.MotionScheme

/**
 * Movimiento de SHITARI: resortes firmes que casi no rebotan, para que todo llegue rápido y frene
 * sin golpe. "Spatial" es para lo que cambia de lugar o tamaño; "effects" para color y opacidad,
 * que nunca se pasan de largo.
 *
 * Se usa con MaterialTheme.motionScheme; los componentes de Material ya lo toman solos.
 */
object ShitariMotion : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = spring(0.86f, 420f)
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = spring(0.88f, 900f)
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = spring(0.86f, 240f)
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> =
        spring(Spring.DampingRatioNoBouncy, 1500f)

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> =
        spring(Spring.DampingRatioNoBouncy, 3400f)

    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> =
        spring(Spring.DampingRatioNoBouncy, 700f)
}
