@file:Suppress("INVISIBLE_REFERENCE", "INVISIBLE_MEMBER")

package de.mm20.launcher2.pruebas

import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState as EstadoAndroid
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.style.StyleSpan
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import de.mm20.launcher2.calendar.providers.AndroidCalendarProvider
import de.mm20.launcher2.contacts.providers.ContactProvider
import de.mm20.launcher2.searchable.PinnedLevel
import de.mm20.launcher2.searchable.SavableSearchableRepository
import de.mm20.launcher2.database.AppDatabase
import de.mm20.launcher2.database.entities.SavedSearchableEntity
import de.mm20.launcher2.backup.BackupManager
import de.mm20.launcher2.badges.providers.AppShortcutBadgeProvider
import de.mm20.launcher2.music.MusicService
import de.mm20.launcher2.music.PlaybackState
import de.mm20.launcher2.notifications.Notification
import de.mm20.launcher2.notifications.NotificationRepository
import de.mm20.launcher2.preferences.media.MediaSettings
import de.mm20.launcher2.preferences.ui.SearchUiSettings
import de.mm20.launcher2.search.AppShortcut
import de.mm20.launcher2.search.SavableSearchable
import de.mm20.launcher2.ui.launcher.search.SearchVM
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import java.lang.reflect.Proxy

/** Pruebas de lo que no se ve: búsqueda, música, notificaciones. */
class Servicios : PruebaDePantalla() {

    /** Enter justo después de escribir no tiene que abrir lo que se había buscado antes. */
    @Test
    fun enterRapidoNoAbreElResultadoAnterior() {
        traer<SearchUiSettings>().setLaunchOnEnter(true)
        val vm = SearchVM()
        esperarHasta("que cargue el ajuste") { vm.launchOnEnter.value }
        fun mejor() = (vm.bestMatch.value as? SavableSearchable)?.label
        vm.search("fortnite")
        esperarHasta("Fortnite") { mejor() == "Fortnite" }
        vm.search("whatsapp")
        val abiertas = shadowOf(app)
        while (abiertas.nextStartedActivity != null) Unit
        // La primera respuesta que llega trae todavía los resultados viejos
        val vistos = mutableListOf<String?>()
        esperarHasta("WhatsApp") {
            if (vm.puedeAbrir()) vistos += mejor()
            mejor() == "WhatsApp" && vm.puedeAbrir()
        }
        assertFalse("Se podía abrir: $vistos", "Fortnite" in vistos)
    }

    private fun SearchVM.puedeAbrir(): Boolean = runCatching {
        SearchVM::class.java.getDeclaredField("bestMatchReady").apply { isAccessible = true }.getBoolean(this)
    }.getOrDefault(true)

    @Suppress("UNCHECKED_CAST")
    private fun ponerNotificaciones(lista: List<Notification>) {
        val campo = NotificationRepository::class.java.getDeclaredField("_notifications")
        campo.isAccessible = true
        (campo.get(traer<NotificationRepository>()) as MutableStateFlow<List<Notification>>).value = lista
    }

    private fun notificacion(extras: Bundle = Bundle(), flags: Int = 0) = Notification(
        id = 1, key = "k", packageName = "com.falsa.spotify", postTime = 1L, isClearable = true,
        canShowBadge = true, number = 3, color = 0, smallIcon = null, extras = extras,
        flags = flags, contentIntent = null,
    )

    @Test
    fun elResumenDeUnGrupoSigueSiendoResumen() {
        val original = notificacion(flags = NotificationCompat.FLAG_GROUP_SUMMARY)
        assertTrue(original.isGroupSummary)
        assertTrue(Notification(original, NotificationListenerService.Ranking()).isGroupSummary)
    }

    /** Muchas apps (WhatsApp, por ejemplo) mandan el texto con negritas o emojis: no es un String. */
    @Test
    fun seLeenLosAvisosConFormato() {
        val aviso = notificacion(Bundle().apply {
            putCharSequence(NotificationCompat.EXTRA_TITLE, SpannableString("Sofi"))
            putCharSequence(NotificationCompat.EXTRA_TEXT, SpannableString("¿Venís?").apply {
                setSpan(StyleSpan(Typeface.BOLD), 0, 3, 0)
            })
        })
        assertEquals("Sofi" to "¿Venís?", aviso.title to aviso.text)
    }

    @Test
    fun laMusicaMarcaBienElTiempo() {
        val musica = traer<MusicService>()
        traer<MediaSettings>().setLists(setOf("com.falsa.spotify"), emptySet())
        val sesion = MediaSession(app, "prueba")
        ponerNotificaciones(listOf(notificacion(Bundle().apply {
            putParcelable(NotificationCompat.EXTRA_MEDIA_SESSION, sesion.sessionToken)
        })))
        var posicion: Long? = null
        var estado: PlaybackState? = null
        val ambito = CoroutineScope(Job() + Dispatchers.Default)
        ambito.launch { musica.position.collect { posicion = it } }
        ambito.launch { musica.playbackState.collect { estado = it } }
        val campo = musica.javaClass.getDeclaredField("currentMediaController").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val controles = campo.get(musica) as SharedFlow<MediaController?>
        esperarHasta("el reproductor") { controles.replayCache.firstOrNull() != null }
        val sombra = shadowOf(controles.replayCache.first()!!)
        esperarHasta("que escuche al reproductor") { sombra.callbacks.size >= 1 }

        fun poner(e: Int, pos: Long, velocidad: Float, hace: Long = 0) {
            val nuevo = EstadoAndroid.Builder()
                .setState(e, pos, velocidad, SystemClock.elapsedRealtime() - hace).build()
            sombra.setPlaybackState(nuevo)
            sombra.executeOnPlaybackStateChanged(nuevo)
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(300)
        }
        // Adelantar con la música en pausa
        poner(EstadoAndroid.STATE_PAUSED, 90_000, 0f)
        assertEquals("en pausa", 90_000L, posicion)
        // Un podcast al doble de velocidad: 10 s de reloj son 20 s de audio
        poner(EstadoAndroid.STATE_PLAYING, 50_000, 2f, hace = 10_000)
        assertTrue("al doble de velocidad: $posicion", posicion!! in 70_000L..73_000L)
        // Mientras carga el tema siguiente no tiene que parecer detenida
        poner(EstadoAndroid.STATE_BUFFERING, 0, 0f)
        assertEquals("cargando", PlaybackState.Playing, estado)
        ambito.coroutineContext[Job]?.cancel()
    }

    @Test
    fun unAccesoDirectoDeUnaAppBorradaNoTrabaLasInsignias() = runBlocking {
        val acceso = Proxy.newProxyInstance(
            javaClass.classLoader, arrayOf(AppShortcut::class.java)
        ) { _, metodo, _ ->
            when (metodo.name) {
                "getPackageName" -> "no.existe"
                else -> null
            }
        } as AppShortcut
        var respondio = false
        withTimeoutOrNull(3000) {
            AppShortcutBadgeProvider(app).getBadge(acceso).firstOrNull()
            respondio = true
        }
        // firstOrNull también da null si termina sin responder: hay que contar respuestas
        var respuestas = 0
        AppShortcutBadgeProvider(app).getBadge(acceso).collect { respuestas++ }
        assertTrue(respondio)
        assertEquals(1, respuestas)
    }

    @Test
    fun elCalendarioSeBuscaSinAcentos() = runBlocking {
        ponerCalendario()
        val eventos = AndroidCalendarProvider(app).search(
            "odontologo", System.currentTimeMillis(), System.currentTimeMillis() + 30L * 86_400_000,
            emptyList(), false, false,
        )
        assertEquals(listOf("Turno odontólogo"), eventos.map { it.label })
    }

    @Test
    fun losContactosSeBuscanSinAcentosYPorNumero() {
        ponerContactos()
        val clase = Class.forName("de.mm20.launcher2.contacts.providers.AndroidContactProvider")
        val constructor = clase.declaredConstructors.first().apply { isAccessible = true }
        val proveedor = constructor.newInstance(app) as ContactProvider
        fun buscar(q: String) = runBlocking { proveedor.search(q, false).map { it.label } }
        assertEquals(listOf("José Benítez"), buscar("jose"))
        assertEquals(listOf("José Benítez"), buscar("BENITEZ"))
        assertEquals(listOf("Ñañdú Pérez"), buscar("nandu"))
        assertEquals(listOf("José Benítez"), buscar("4123"))
        assertEquals(emptyList<String>(), buscar("jase"))
    }

    /** Un respaldo cortado a la mitad no tiene que cerrar la app ni borrar lo que ya hay. */
    @Test
    fun unRespaldoRotoNoBorraNada() = runBlocking {
        val tabla = traer<AppDatabase>().searchableDao()
        tabla.insert(
            SavedSearchableEntity(
                key = "app://x", type = "app", serializedSearchable = "{}",
                launchCount = 1, pinPosition = 2, visibility = 0, weight = 0.5,
            )
        )
        val archivo = File(app.cacheDir, "roto.zip")
        val fuera = File(app.cacheDir, "escapado")
        ZipOutputStream(archivo.outputStream()).use {
            it.putNextEntry(ZipEntry("../escapado")); it.write(1); it.closeEntry()
            it.putNextEntry(ZipEntry("favorites.0000")); it.write(Random(1).nextBytes(50_000)); it.closeEntry()
        }
        archivo.writeBytes(archivo.readBytes().copyOf(20_000))
        val errores = mutableListOf<Throwable>()
        val anterior = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> errores += e }
        val pudo = traer<BackupManager>().restore(archivo.toUri())
        Thread.setDefaultUncaughtExceptionHandler(anterior)
        assertEquals("cerró la app", emptyList<Throwable>(), errores)
        assertFalse("escribió fuera de su carpeta", fuera.exists())
        assertNotNull("borró los favoritos", tabla.getByKey("app://x").first())
        assertEquals(false, pudo)
    }

    /** Mientras una app se actualiza, Android dice que no existe: no hay que olvidar que era favorita. */
    @Test
    fun unaFavoritaQueSeEstaActualizandoNoSePierde() = runBlocking {
        val tabla = traer<AppDatabase>().searchableDao()
        tabla.insert(
            SavedSearchableEntity(
                key = "app://com.actualizandose:.Main", type = "app",
                serializedSearchable = """{"package":"com.actualizandose","activity":".Main"}""",
                launchCount = 40, pinPosition = 2, visibility = 0, weight = 0.8,
            )
        )
        val favoritas = traer<SavableSearchableRepository>()
            .get(minPinnedLevel = PinnedLevel.AutomaticallySorted).first()
        assertEquals("no se muestra", 0, favoritas.size)
        Thread.sleep(500)
        assertNotNull("se borró", tabla.getByKey("app://com.actualizandose:.Main").first())
    }
}
