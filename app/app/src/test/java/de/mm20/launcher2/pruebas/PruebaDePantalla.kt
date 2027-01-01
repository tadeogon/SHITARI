package de.mm20.launcher2.pruebas

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Looper
import android.os.Process
import android.os.UserManager
import android.view.View
import android.view.WindowInsetsController
import android.view.WindowManager
import android.view.inspector.WindowInspector
import androidx.compose.runtime.MutableState
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.Lifecycle
import androidx.navigation3.runtime.NavKey
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.Configuration as ConfiguracionDeTareas
import androidx.work.WorkManager
import de.mm20.launcher2.LauncherApplication
import de.mm20.launcher2.database.AppDatabase
import de.mm20.launcher2.permissions.PermissionsManager
import de.mm20.launcher2.preferences.ColorScheme
import de.mm20.launcher2.preferences.IconShape
import de.mm20.launcher2.preferences.ui.UiSettings
import de.mm20.launcher2.ui.launcher.LauncherActivity
import de.mm20.launcher2.ui.settings.SettingsActivity
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.PuenteRobolectric
import org.robolectric.shadows.ShadowEnvironment
import org.robolectric.shadows.ShadowUserManager
import org.robolectric.util.ReflectionHelpers
import java.io.File
import java.time.Duration
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Base de las pruebas de pantalla: abre las actividades reales de SHITARI sobre un Android 17
 * simulado, con el tamaño del S25 Ultra (1080 x 2340, 450 dpi), y guarda lo que se ve como PNG.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [37],
    application = LauncherApplication::class,
    qualifiers = "es-rAR-w384dp-h832dp-long-round-highdr-port-notnight-450dpi",
    shadows = [SombraFondo::class, SombraAccesos::class],
)
abstract class PruebaDePantalla {

    @get:Rule
    val regla: ComposeTestRule = createEmptyComposeRule()

    protected val app: Application get() = ApplicationProvider.getApplicationContext()

    protected inline fun <reified T : Any> traer(): T = GlobalContext.get().get()

    private var escenario: ActivityScenario<out Activity>? = null
    protected lateinit var actividad: Activity
        private set

    @Before
    fun prepararTelefono() {
        regla.mainClock.autoAdvance = false
        LlaveroFalso.instalar()
        com.balsikandar.crashreporter.CrashReporter.initialize(app)
        PuenteRobolectric.ponerBarras(34, 24)
        ShadowEnvironment.addExternalDir("almacenamiento")
        // WorkManager es único por proceso: hay que olvidar el de la prueba anterior.
        val trabajos = Class.forName("androidx.work.impl.WorkManagerImpl")
        ReflectionHelpers.setStaticField(trabajos, "sDelegatedInstance", null)
        ReflectionHelpers.setStaticField(trabajos, "sDefaultInstance", null)
        // Las tareas programadas (clima, monedas) quedan en cola pero no salen a internet.
        WorkManager.initialize(
            app, ConfiguracionDeTareas.Builder().setExecutor { }.setTaskExecutor { }.build()
        )
        shadowOf(app).grantPermissions(
            Manifest.permission.READ_CALENDAR,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.CALL_PHONE,
        )
        instalarAppsFalsas(app)
        ponerBateria(app)
        ponerCalendario()
        shadowOf(app.getSystemService(UserManager::class.java))
            .setUserState(Process.myUserHandle(), ShadowUserManager.UserState.STATE_RUNNING_UNLOCKED)
        // La app ya arrancó: que vuelva a mirar los perfiles y, con eso, las apps instaladas.
        app.sendBroadcast(Intent(Intent.ACTION_PROFILE_ACCESSIBLE))
        Fondo.actual = Fondo.Oscuro
        // El Android simulado no arma la paleta "Material You" del fondo: que la calcule la app.
        traer<UiSettings>().setCompatModeColors(true)
        // One UI recorta los íconos con forma de "squircle".
        traer<UiSettings>().setIconShape(IconShape.Squircle)
        traer<PermissionsManager>().reportNotificationListenerState(true)
    }

    @After
    fun apagarTelefono() {
        escenario?.close()
        avanzar(100)
        stopKoin()
        // La base de datos queda guardada en una variable estática: sin esto, la prueba
        // siguiente usaría la de esta.
        ReflectionHelpers.setStaticField(AppDatabase::class.java, "_instance", null)
    }

    /** Deja correr la app [ms] milisegundos simulados, con lugar para el trabajo de fondo. */
    protected fun avanzar(ms: Long = 1000) {
        var paso = 0L
        while (paso < ms) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(CUADRO))
            regla.mainClock.advanceTimeBy(CUADRO)
            if ((paso / CUADRO) % 4 == 0L) Thread.sleep(6)
            paso += CUADRO
        }
    }

    /** Espera a que [condicion] se cumpla; falla con [mensaje] si pasan 10 s reales. */
    protected fun esperarHasta(mensaje: String, condicion: () -> Boolean) {
        val limite = System.nanoTime() + 10_000_000_000L
        while (!condicion()) {
            check(System.nanoTime() < limite) { "No llegó a pasar: $mensaje" }
            avanzar(64)
        }
    }

    protected fun modo(oscuro: Boolean) {
        traer<UiSettings>().setColorScheme(if (oscuro) ColorScheme.Dark else ColorScheme.Light)
        avanzar(700)
    }

    protected fun abrirInicio(): LauncherActivity {
        val s = ActivityScenario.launch<LauncherActivity>(
            Intent(app, LauncherActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
        )
        escenario = s
        s.onActivity { actividad = it }
        avanzar(1500)
        return actividad as LauncherActivity
    }

    /** Como el gesto de inicio con SHITARI ya a la vista: pausa, aviso nuevo y vuelta. */
    protected fun tocarInicio() {
        escenario!!.moveToState(Lifecycle.State.STARTED)
        // Con el celu exigido, Android tarda en avisar.
        Thread.sleep(100)
        escenario!!.onActivity {
            InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(
                it, Intent(app, LauncherActivity::class.java)
                    .setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            )
        }
        escenario!!.moveToState(Lifecycle.State.RESUMED)
        avanzar(1500)
    }

    protected fun abrirAjustes(ruta: NavKey? = null): SettingsActivity {
        val s = ActivityScenario.launch<SettingsActivity>(
            Intent(app, SettingsActivity::class.java)
        )
        escenario = s
        s.onActivity { actividad = it }
        if (ruta != null) irA(ruta)
        avanzar(1500)
        return actividad as SettingsActivity
    }

    /** Cambia de pantalla dentro de Ajustes sin tener que tocar los menús. */
    protected fun irA(ruta: NavKey) {
        val estado = ReflectionHelpers.getField<MutableState<NavKey?>>(
            actividad, "initialRoute\$delegate"
        )
        estado.value = ruta
        avanzar(1200)
    }

    /** Guarda la pantalla completa (fondo, ventanas, diálogos y barras) en capturas/[nombre].png */
    protected fun captura(nombre: String): File {
        val metricas = app.resources.displayMetrics
        val ancho = metricas.widthPixels
        val alto = metricas.heightPixels
        val pantalla = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(pantalla)

        val fondo = Fondo.actual.dibujar(ancho, alto)
        val radio = runCatching {
            ReflectionHelpers.getField<Int>(actividad.window, "mBackgroundBlurRadius")
        }.getOrDefault(0)
        canvas.drawBitmap(desenfocar(fondo, radio), 0f, 0f, null)

        for (raiz in WindowInspector.getGlobalWindowViews()) {
            if (raiz.visibility != View.VISIBLE || raiz.width == 0 || raiz.height == 0) continue
            val lp = raiz.layoutParams as? WindowManager.LayoutParams
            if (lp != null && lp.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0) {
                canvas.drawColor(Color.argb((lp.dimAmount * 255).toInt(), 0, 0, 0))
            }
            val lugar = IntArray(2)
            raiz.getLocationOnScreen(lugar)
            canvas.drawBitmap(
                PuenteRobolectric.dibujar(raiz), lugar[0].toFloat(), lugar[1].toFloat(), null
            )
        }
        dibujarBarras(canvas, ancho, alto, metricas.density)

        val carpeta = File(System.getProperty("shitari.capturas") ?: "capturas")
        carpeta.mkdirs()
        val archivo = File(carpeta, "$nombre.png")
        archivo.outputStream().use { pantalla.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("CAPTURA ${archivo.absolutePath}")
        return archivo
    }

    /** [captura] en modo claro y en modo oscuro: nombre-claro.png y nombre-oscuro.png */
    protected fun capturaClaroYOscuro(nombre: String) {
        modo(oscuro = false)
        captura("$nombre-claro")
        modo(oscuro = true)
        captura("$nombre-oscuro")
    }

    private fun dibujarBarras(canvas: Canvas, ancho: Int, alto: Int, densidad: Float) {
        val apariencia = actividad.window.insetsController?.systemBarsAppearance ?: 0
        fun tinta(bandera: Int) =
            if (apariencia and bandera != 0) Color.BLACK else Color.WHITE

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = tinta(WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS)
        p.textSize = 14f * densidad
        p.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val y = 22f * densidad
        canvas.drawText(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), 24f * densidad, y, p)
        // Batería
        val derecha = ancho - 24f * densidad
        canvas.drawRoundRect(
            RectF(derecha - 22f * densidad, y - 10.5f * densidad, derecha, y + 0.5f * densidad),
            4f * densidad, 4f * densidad, p
        )
        // Señal
        for (i in 0..3) {
            val x = derecha - (44f - i * 4.5f) * densidad
            canvas.drawRoundRect(
                RectF(x, y - (3f + i * 2.5f) * densidad, x + 3f * densidad, y),
                densidad, densidad, p
            )
        }
        // Cámara frontal
        p.color = Color.BLACK
        canvas.drawCircle(ancho / 2f, 17f * densidad, 6f * densidad, p)
        // Línea de gestos
        p.color = tinta(WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS)
        p.alpha = 200
        canvas.drawRoundRect(
            RectF(
                ancho / 2f - 54f * densidad, alto - 12f * densidad,
                ancho / 2f + 54f * densidad, alto - 9f * densidad
            ),
            2f * densidad, 2f * densidad, p
        )
    }

    private companion object {
        const val CUADRO = 16L
    }
}
