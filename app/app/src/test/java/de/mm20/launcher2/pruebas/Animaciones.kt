package de.mm20.launcher2.pruebas

import android.os.Looper
import android.view.View
import java.util.concurrent.atomic.AtomicReference
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.WindowRecomposerFactory
import androidx.compose.ui.platform.WindowRecomposerPolicy
import de.mm20.launcher2.LauncherApplication
import de.mm20.launcher2.database.AppDatabase
import de.mm20.launcher2.preferences.AnimationMode
import de.mm20.launcher2.preferences.ui.UiSettings
import org.koin.core.context.GlobalContext
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.Assert.assertEquals
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.koin.core.context.stopKoin
import org.robolectric.util.ReflectionHelpers
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

/** La opción Animaciones manda sobre la escala del celu, que en el de Tade está en cero. */
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [37],
    application = LauncherApplication::class,
    qualifiers = "es-rAR-w384dp-h832dp-long-round-highdr-port-notnight-450dpi",
    shadows = [SombraFondo::class, SombraAccesos::class],
)
class Animaciones {
    @Before
    fun preparar() = LlaveroFalso.instalar()

    @After
    fun limpiar() {
        stopKoin()
        ReflectionHelpers.setStaticField(AppDatabase::class.java, "_instance", null)
    }

    @OptIn(InternalComposeUiApi::class)
    @Test
    fun laOpcionMandaSobreElCelu() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        Settings.Global.putFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        val ajustes = GlobalContext.get().get<UiSettings>()
        val actividad = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val vista = View(actividad.get())
        actividad.get().setContentView(vista)
        // Lo mismo que hace Compose al abrir una pantalla.
        val fabrica = ReflectionHelpers
            .getField<AtomicReference<WindowRecomposerFactory>>(WindowRecomposerPolicy, "factory")
        val escala = fabrica.get().createRecomposer(vista)
            .effectCoroutineContext[MotionDurationScale]
        fun esperar(valor: Float) {
            repeat(100) {
                shadowOf(Looper.getMainLooper()).idle()
                if (escala?.scaleFactor == valor) return
                Thread.sleep(20)
            }
            assertEquals(valor, escala?.scaleFactor)
        }
        esperar(0f)
        ajustes.setAnimations(AnimationMode.Always)
        esperar(1f)
        ajustes.setAnimations(AnimationMode.Never)
        esperar(0f)
        actividad.destroy()
    }
}
