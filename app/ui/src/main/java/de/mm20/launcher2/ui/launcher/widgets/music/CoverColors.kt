package de.mm20.launcher2.ui.launcher.widgets.music

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.scale
import de.mm20.launcher2.ui.locals.LocalDarkTheme
import hct.Hct
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Los colores de la tarjeta de música. */
@Immutable
internal data class CoverColors(
    val container: Color,
    val content: Color,
    val soft: Color,
    val track: Color,
    val button: Color,
    val onButton: Color,
)

/**
 * Colores sacados de la tapa del disco: el tono que más pesa, llevado a una claridad en la que
 * el texto siempre se lee. Sin tapa, o con una en blanco y negro, quedan los de SHITARI.
 */
@Composable
internal fun rememberCoverColors(art: Bitmap?): CoverColors {
    val dark = LocalDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val neutral = remember(scheme) {
        CoverColors(
            container = Color.Transparent,
            content = scheme.onSurface,
            soft = scheme.onSurfaceVariant,
            track = scheme.onSurface.copy(alpha = 0.14f),
            button = scheme.onSurface,
            onButton = scheme.surface.copy(alpha = 1f),
        )
    }
    val main by produceState<Hct?>(null, art) {
        value = art?.let { withContext(Dispatchers.Default) { mainColorOf(it) } }
    }
    return remember(neutral, main, dark) {
        val color = main ?: return@remember neutral
        fun tone(tone: Double, chroma: Double) =
            Color(Hct.from(color.hue, color.chroma.coerceAtMost(chroma), tone).toInt())
        if (dark) CoverColors(
            container = tone(19.0, 34.0),
            content = tone(96.0, 8.0),
            soft = tone(78.0, 20.0),
            track = tone(34.0, 34.0),
            button = tone(89.0, 26.0),
            onButton = tone(14.0, 30.0),
        ) else CoverColors(
            container = tone(90.0, 24.0),
            content = tone(12.0, 24.0),
            soft = tone(38.0, 28.0),
            track = tone(80.0, 26.0),
            button = tone(26.0, 40.0),
            onButton = tone(98.0, 6.0),
        )
    }
}

@Composable
internal fun animatedCoverColors(colors: CoverColors): CoverColors {
    val spec = MaterialTheme.motionScheme.slowEffectsSpec<Color>()
    val container by animateColorAsState(colors.container, spec)
    val content by animateColorAsState(colors.content, spec)
    val soft by animateColorAsState(colors.soft, spec)
    val track by animateColorAsState(colors.track, spec)
    val button by animateColorAsState(colors.button, spec)
    val onButton by animateColorAsState(colors.onButton, spec)
    return CoverColors(container, content, soft, track, button, onButton)
}

/** El tono dominante, pesando cada punto por su intensidad, o null si la imagen es gris. */
private fun mainColorOf(art: Bitmap): Hct? {
    val software = if (art.config == Bitmap.Config.HARDWARE) {
        art.copy(Bitmap.Config.ARGB_8888, false) ?: return null
    } else art
    val small = software.scale(Side, Side)
    val pixels = IntArray(Side * Side)
    small.getPixels(pixels, 0, Side, 0, 0, Side, Side)

    val weight = DoubleArray(Bins)
    val chroma = DoubleArray(Bins)
    val count = IntArray(Bins)
    for (pixel in pixels) {
        val hct = Hct.fromInt(pixel)
        if (hct.chroma < 10 || hct.tone < 8 || hct.tone > 97) continue
        val bin = (hct.hue / 360 * Bins).toInt().coerceIn(0, Bins - 1)
        weight[bin] += hct.chroma
        chroma[bin] += hct.chroma
        count[bin]++
    }
    // Cada tono suma también sus vecinos, para que un degradé no se reparta en varios.
    val best = weight.indices.maxBy {
        weight[it] + 0.6 * (weight[(it + 1) % Bins] + weight[(it + Bins - 1) % Bins])
    }
    if (count[best] < pixels.size / 40) return null
    return Hct.from((best + 0.5) * 360 / Bins, chroma[best] / count[best], 50.0)
}

private const val Side = 28
private const val Bins = 24
