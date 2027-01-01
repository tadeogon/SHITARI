package de.mm20.launcher2.ui.modifier

import androidx.annotation.FloatRange
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Oscurece apenas arriba y abajo del fondo de pantalla, donde van la barra de estado, el reloj y el
 * buscador. Es para los fondos claros en los que el texto igual va en blanco.
 */
fun Modifier.wallpaperVeil(@FloatRange(0.0, 1.0) strength: Float): Modifier {
    if (strength <= 0f) return this
    val dark = Color.Black
    return drawBehind {
        drawRect(
            Brush.verticalGradient(
                0f to dark.copy(alpha = 0.34f * strength),
                0.14f to Color.Transparent,
                0.45f to Color.Transparent,
                0.78f to dark.copy(alpha = 0.30f * strength),
                1f to dark.copy(alpha = 0.44f * strength),
            )
        )
    }
}
