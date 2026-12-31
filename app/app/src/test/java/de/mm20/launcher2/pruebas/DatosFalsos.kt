package de.mm20.launcher2.pruebas

import android.app.Application
import android.app.PendingIntent
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.media.session.PlaybackState.CustomAction
import android.net.Uri
import android.os.BatteryManager
import android.provider.CalendarContract
import android.provider.ContactsContract
import de.mm20.launcher2.database.AppDatabase
import de.mm20.launcher2.music.MusicService
import de.mm20.launcher2.music.PlaybackState
import de.mm20.launcher2.music.SupportedActions
import de.mm20.launcher2.preferences.WidgetScreenTarget
import de.mm20.launcher2.weather.Forecast
import de.mm20.launcher2.widgets.AllAppsWidget
import de.mm20.launcher2.widgets.AppsWidget
import de.mm20.launcher2.widgets.CalendarWidget
import de.mm20.launcher2.widgets.MusicWidget
import de.mm20.launcher2.widgets.NotesWidget
import de.mm20.launcher2.widgets.NotesWidgetConfig
import de.mm20.launcher2.widgets.WeatherWidget
import de.mm20.launcher2.widgets.Widget
import de.mm20.launcher2.widgets.WidgetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowContentResolver
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import kotlin.math.sin

/** Batería al 76 %, sin cargar. */
fun ponerBateria(app: Application, nivel: Int = 76) {
    val bateria = shadowOf(app.getSystemService(BatteryManager::class.java))
    bateria.setIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY, nivel)
    app.sendStickyBroadcast(
        Intent(Intent.ACTION_BATTERY_CHANGED)
            .putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_DISCHARGING)
            .putExtra(BatteryManager.EXTRA_LEVEL, nivel)
            .putExtra(BatteryManager.EXTRA_SCALE, 100)
    )
}

/** Pronóstico de Posadas para una semana. */
fun ponerClima() = runBlocking {
    val base: AppDatabase = GlobalContext.get().get()
    val hora = 3_600_000L
    val inicio = System.currentTimeMillis() / hora * hora
    val estados = listOf(
        Forecast.CLEAR to "Despejado",
        Forecast.PARTLY_CLOUDY to "Parcialmente nublado",
        Forecast.LIGHT_RAIN to "Lluvia débil",
        Forecast.THUNDERSTORM to "Tormenta",
        Forecast.OVERCAST to "Nublado",
    )
    val datos = (0 until 24 * 7).map { i ->
        val cuando = inicio + i * hora
        val h = java.time.Instant.ofEpochMilli(cuando).atZone(ZoneId.systemDefault()).hour
        val (icono, texto) = estados[(i / 9) % estados.size]
        Forecast(
            timestamp = cuando,
            temperature = 273.15 + 27 + 6 * sin((h - 9) / 24.0 * 2 * Math.PI) - (i / 24) * 0.7,
            minTemp = 273.15 + 21, maxTemp = 273.15 + 34,
            pressure = 1009.0, humidity = 68.0,
            icon = icono, condition = texto, clouds = 40,
            windSpeed = 3.6, windDirection = 45.0,
            precipitation = if (icono == Forecast.LIGHT_RAIN) 1.4 else 0.0,
            precipProbability = if (icono == Forecast.LIGHT_RAIN) 60 else 10,
            uvIndex = 7.0,
            night = h !in 6..19,
            location = "Posadas", provider = "MET Norway",
            updateTime = System.currentTimeMillis(),
        ).toDatabaseEntity()
    }
    withContext(Dispatchers.IO) { base.weatherDao().replaceAll(datos) }
}

private fun caratula(): Bitmap {
    val b = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888)
    val c = Canvas(b)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = LinearGradient(
        0f, 0f, 600f, 600f,
        intArrayOf(0xFFFF7A59.toInt(), 0xFFE0457B.toInt(), 0xFF4A2A82.toInt()), null,
        Shader.TileMode.CLAMP
    )
    c.drawRect(0f, 0f, 600f, 600f, p)
    p.shader = null
    p.color = Color.argb(230, 255, 236, 200)
    c.drawCircle(380f, 230f, 110f, p)
    p.color = Color.argb(200, 28, 16, 56)
    c.drawRect(0f, 430f, 600f, 600f, p)
    return b
}

/** Reproductor de mentira: suena un tema con carátula. */
class MusicaFalsa : MusicService {
    override val playbackState = flowOf(PlaybackState.Playing)
    override val title = flowOf<String?>("Kilómetro 11")
    override val artist = flowOf<String?>("Chango Spasiuk")
    override val album = flowOf<String?>("Tierra Colorada")
    private val tapa = caratula()
    override val albumArt = flowOf<Bitmap?>(tapa)
    override val position = flowOf<Long?>(84_000L)
    override val duration = flowOf<Long?>(231_000L)
    override val supportedActions = flowOf(SupportedActions(seekTo = true))
    override val lastPlayerPackage: String? = "com.falsa.spotify"
    override fun next() {}
    override fun previous() {}
    override fun pause() {}
    override fun play() {}
    override fun togglePause() {}
    override fun seekTo(position: Long) {}
    override fun performCustomAction(action: CustomAction) {}
    override fun openPlayer(): PendingIntent? = null
    override fun openPlayerChooser(context: Context) {}
    override suspend fun getInstalledPlayerPackages() = setOf("com.falsa.spotify")
    override fun resetPlayer() {}
}

fun ponerMusica() = loadKoinModules(module { single<MusicService> { MusicaFalsa() } })

/** Calendario del sistema con la agenda de una semana de trabajo. */
class CalendarioFalso : ContentProvider() {
    private data class Evento(
        val titulo: String, val dia: Long, val desde: LocalTime, val minutos: Long,
        val color: Long, val lugar: String = "", val todoElDia: Boolean = false,
    )

    private val eventos = listOf(
        Evento("Mostrar depto de Av. Mitre", 0, LocalTime.of(23, 0), 45, 0xFF1A73E8, "Av. Mitre 1850, Posadas"),
        Evento("Firma de contrato: Fam. Benítez", 1, LocalTime.of(9, 30), 60, 0xFF0B8043, "Oficina Solari"),
        Evento("Cumple de Sofi", 1, LocalTime.MIDNIGHT, 1440, 0xFFD81B60, todoElDia = true),
        Evento("Cobro de expensas", 2, LocalTime.of(10, 0), 30, 0xFFF4511E),
        Evento("Turno odontólogo", 3, LocalTime.of(17, 15), 30, 0xFF8E24AA, "San Martín 2210"),
        Evento("Partida de CS2 con los pibes", 4, LocalTime.of(22, 0), 120, 0xFF3949AB),
    )

    override fun onCreate() = true
    override fun query(
        uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?
    ): Cursor {
        val columnas = projection ?: emptyArray()
        val cursor = MatrixCursor(columnas)
        val ruta = uri.path.orEmpty()
        val zona = ZoneId.systemDefault()
        if (ruta.contains("instances")) {
            val limites = uri.pathSegments.takeLast(2).mapNotNull { it.toLongOrNull() }
            eventos.forEachIndexed { i, e ->
                val zonaEvento = if (e.todoElDia) ZoneId.of("UTC") else zona
                val inicio = LocalDate.now().plusDays(e.dia).atTime(e.desde)
                    .atZone(zonaEvento).toInstant().toEpochMilli()
                val fin = inicio + e.minutos * 60_000
                if (limites.size == 2 && (fin < limites[0] || inicio > limites[1])) return@forEachIndexed
                val buscado = selectionArgs?.firstOrNull()
                if (buscado != null && !e.titulo.coincideLike(buscado)) return@forEachIndexed
                cursor.addRow(columnas.map<String, Any?> {
                    when (it) {
                        CalendarContract.Instances.EVENT_ID -> i + 1L
                        CalendarContract.Instances.TITLE -> e.titulo
                        CalendarContract.Instances.BEGIN -> inicio
                        CalendarContract.Instances.END -> fin
                        CalendarContract.Instances.ALL_DAY -> if (e.todoElDia) 1 else 0
                        CalendarContract.Instances.DISPLAY_COLOR -> e.color.toInt()
                        CalendarContract.Instances.EVENT_LOCATION -> e.lugar
                        CalendarContract.Instances.CALENDAR_ID -> 1L
                        CalendarContract.Instances.DESCRIPTION -> ""
                        CalendarContract.Instances.CALENDAR_DISPLAY_NAME -> "Trabajo"
                        else -> null
                    }
                })
            }
        } else if (ruta.contains("calendars")) {
            cursor.addRow(columnas.map<String, Any?> {
                when (it) {
                    CalendarContract.Calendars._ID -> 1L
                    CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, CalendarContract.Calendars.NAME -> "Trabajo"
                    CalendarContract.Calendars.ACCOUNT_NAME, CalendarContract.Calendars.OWNER_ACCOUNT -> "ejemplo@correo.com"
                    CalendarContract.Calendars.CALENDAR_COLOR -> 0xFF1A73E8.toInt()
                    else -> null
                }
            })
        }
        return cursor
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}

/** Como el LIKE de la base de datos de Android: % es cualquier cosa y _ una letra cualquiera. */
fun String.coincideLike(patron: String): Boolean = Regex(
    patron.map { if (it == '%') ".*" else if (it == '_') "." else Regex.escape(it.toString()) }.joinToString(""),
    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
).matches(this)

/** Agenda de contactos con lo justo para probar la búsqueda. */
class ContactosFalsos : ContentProvider() {
    private val contactos = listOf("José Benítez" to "3764123456", "Ñañdú Pérez" to "3764999888")

    override fun onCreate() = true
    override fun query(
        uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?
    ): Cursor {
        val ruta = uri.path.orEmpty()
        val datos = ContactsContract.Data.CONTENT_URI.path!!
        val columnas = projection ?: arrayOf("_id", "mimetype", "data1", "data2", "data3", "account_type_and_data_set")
        val cursor = MatrixCursor(columnas)
        contactos.forEachIndexed { i, (nombre, numero) ->
            val id = i + 1L
            fun fila(vararg extra: Pair<String, Any?>) {
                val valores = mapOf<String, Any?>(
                    "_id" to id, "contact_id" to id, "lookup" to "clave$id",
                    "display_name" to nombre, "display_name_alt" to nombre,
                    "sort_key" to nombre, "phonetic_name" to null,
                ) + extra
                cursor.addRow(columnas.map { valores[it] })
            }
            when {
                ruta.contains("/filter/") -> {
                    if (uri.lastPathSegment.orEmpty() in numero) fila()
                }
                ruta == datos -> if (Regex("\\b$id\\b").containsMatchIn(selection.orEmpty())) {
                    fila("mimetype" to ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE, "data1" to nombre)
                    fila("mimetype" to ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE, "data1" to numero, "data2" to 2)
                }
                selection.orEmpty().contains("LIKE") -> if (selectionArgs!!.any { nombre.coincideLike(it) }) fila()
                else -> if (selectionArgs?.contains("$id") ?: Regex("\\b$id\\b").containsMatchIn(selection.orEmpty())) fila()
            }
        }
        return cursor
    }

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}

fun ponerContactos() {
    ShadowContentResolver.registerProviderInternal(ContactsContract.AUTHORITY, ContactosFalsos())
}

fun ponerCalendario() {
    ShadowContentResolver.registerProviderInternal(CalendarContract.AUTHORITY, CalendarioFalso())
}

private val notaDeEjemplo = """
    # Pendientes
    - [x] Llamar al plomero por el 3° B
    - [ ] Mandar la liquidación de diciembre
    - [ ] Pasar el **índice ICL** al contrato de Rivas
""".trimIndent()

/** Reemplaza los widgets de la pantalla de widgets. */
fun ponerWidgets(
    widgets: List<Widget> = listOf(
        WeatherWidget(UUID.randomUUID()),
        MusicWidget(UUID.randomUUID()),
        CalendarWidget(UUID.randomUUID()),
        NotesWidget(UUID.randomUUID(), NotesWidgetConfig(storedText = notaDeEjemplo)),
        AppsWidget(UUID.randomUUID()),
        AllAppsWidget(UUID.randomUUID()),
    )
) {
    val repo: WidgetRepository = GlobalContext.get().get()
    repo.set(widgets, WidgetScreenTarget.Default.id)
}
