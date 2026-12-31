package de.mm20.launcher2.ui.theme

import androidx.compose.foundation.background
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Superficie de SHITARI: plana, un solo color. La sombra ([lift]) queda para lo que de verdad está
 * arriba de otra cosa: un menú, una tarjeta que se arrastra.
 */
fun Modifier.launcherSurface(
    shape: Shape,
    color: Color,
    lift: Dp = 0.dp,
): Modifier {
    // Debajo de una superficie translúcida la sombra se ve como una mancha.
    val base = if (lift > 0.dp && color.alpha >= 0.99f) {
        this.shadow(elevation = lift, shape = shape, clip = false)
    } else this
    return base
        .background(color, shape)
        .clip(shape)
}

/** Fondo de las pantallas completas y las hojas (Ajustes, editores). */
val ColorScheme.page: Color
    get() = if (background == surfaceBright) surfaceContainer else background

/** Fondo de las filas y grupos que se apoyan sobre [page]. */
val ColorScheme.card: Color
    get() = surfaceBright
