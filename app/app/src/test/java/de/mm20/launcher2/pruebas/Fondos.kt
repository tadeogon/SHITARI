package de.mm20.launcher2.pruebas

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowWallpaperManager
import java.util.Random
import kotlin.math.sin

/** Fondos de pantalla dibujados por código, con aspecto de foto: uno claro y otro oscuro. */
enum class Fondo(
    private val cielo: IntArray,
    private val sol: Int,
    private val cerros: IntArray,
) {
    Claro(
        cielo = intArrayOf(0xFFBFD9EA.toInt(), 0xFFE9EEF0.toInt(), 0xFFFBEBD9.toInt()),
        sol = 0xCCFFFFFF.toInt(),
        cerros = intArrayOf(
            0xFFC3D3DA.toInt(), 0xFFA5BEC4.toInt(), 0xFF86A8A6.toInt(),
            0xFF64897F.toInt(), 0xFF44695D.toInt(),
        ),
    ),
    Oscuro(
        cielo = intArrayOf(0xFF0B1026.toInt(), 0xFF2B2350.toInt(), 0xFFB0506A.toInt()),
        sol = 0x99FFB37A.toInt(),
        cerros = intArrayOf(
            0xFF5A3560.toInt(), 0xFF3D2850.toInt(), 0xFF271D3F.toInt(),
            0xFF16142C.toInt(), 0xFF0A0B1A.toInt(),
        ),
    );

    fun dibujar(ancho: Int, alto: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val w = ancho.toFloat()
        val h = alto.toFloat()

        paint.shader = LinearGradient(0f, 0f, 0f, h * 0.75f, cielo, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = RadialGradient(
            w * 0.68f, h * 0.44f, w * 0.75f, sol, Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        val azar = Random(7)
        if (this == Oscuro) {
            repeat(140) {
                paint.color = Color.argb(40 + azar.nextInt(150), 255, 255, 255)
                canvas.drawCircle(
                    azar.nextFloat() * w, azar.nextFloat() * h * 0.42f,
                    1f + azar.nextFloat() * 2f, paint
                )
            }
        }
        cerros.forEachIndexed { i, color ->
            val base = h * (0.52f + i * 0.1f)
            val fases = FloatArray(5) { azar.nextFloat() * 6.28f }
            val path = Path().apply { moveTo(0f, h) }
            var x = 0f
            while (x <= w) {
                val t = x / w
                val y = base -
                        h * 0.045f * sin(t * 3.1f + fases[0]) -
                        h * 0.022f * sin(t * 7.7f + fases[1]) -
                        h * 0.008f * sin(t * 19f + fases[2]) -
                        h * 0.003f * sin(t * 47f + fases[3])
                path.lineTo(x, y)
                x += 3f
            }
            path.lineTo(w, h)
            path.close()
            paint.color = color
            canvas.drawPath(path, paint)
        }
        return bitmap
    }

    companion object {
        /** El que ve la app como fondo del sistema en la prueba actual. */
        @Volatile
        var actual: Fondo = Oscuro
    }
}

/** Hace que el sistema informe los colores del fondo de prueba, como en el celu. */
@Implements(WallpaperManager::class)
class SombraFondo : ShadowWallpaperManager() {
    @Implementation
    fun getWallpaperColors(@Suppress("UNUSED_PARAMETER") which: Int): WallpaperColors {
        val muestra = Fondo.actual.dibujar(108, 234)
        return WallpaperColors.fromBitmap(muestra)
    }
}

/** Desenfoque simple para imitar el que el sistema aplica al fondo detrás de la ventana. */
fun desenfocar(original: Bitmap, radio: Int): Bitmap {
    if (radio <= 0) return original
    val factor = (radio / 3).coerceIn(2, 24)
    val chico = Bitmap.createScaledBitmap(
        original, original.width / factor, original.height / factor, true
    )
    val w = chico.width
    val h = chico.height
    var origen = IntArray(w * h).also { chico.getPixels(it, 0, w, 0, 0, w, h) }
    var destino = IntArray(w * h)
    val r = 3
    repeat(3) {
        for (horizontal in listOf(true, false)) {
            for (y in 0 until h) for (x in 0 until w) {
                var rojo = 0; var verde = 0; var azul = 0; var n = 0
                for (d in -r..r) {
                    val xx = if (horizontal) (x + d).coerceIn(0, w - 1) else x
                    val yy = if (horizontal) y else (y + d).coerceIn(0, h - 1)
                    val c = origen[yy * w + xx]
                    rojo += Color.red(c); verde += Color.green(c); azul += Color.blue(c); n++
                }
                destino[y * w + x] = Color.rgb(rojo / n, verde / n, azul / n)
            }
            val t = origen; origen = destino; destino = t
        }
    }
    val borroso = Bitmap.createBitmap(origen, w, h, Bitmap.Config.ARGB_8888)
    return Bitmap.createScaledBitmap(borroso, original.width, original.height, true)
}
