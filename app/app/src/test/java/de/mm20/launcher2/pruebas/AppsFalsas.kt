package de.mm20.launcher2.pruebas

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.os.Process
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLauncherApps
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter

/** Una app de mentira para las pruebas. El ícono es propio: no copia el logo real. */
data class AppFalsa(
    val nombre: String,
    val paquete: String,
    val icono: String,
    val color: Long,
    val color2: Long = color,
    val tinta: Int = Color.WHITE,
    val categoria: Int = ApplicationInfo.CATEGORY_UNDEFINED,
)

private const val SOCIAL = ApplicationInfo.CATEGORY_SOCIAL
private const val PLATA = ApplicationInfo.CATEGORY_PRODUCTIVITY
private const val VIDEO = ApplicationInfo.CATEGORY_VIDEO
private const val AUDIO = ApplicationInfo.CATEGORY_AUDIO
private const val MAPAS = ApplicationInfo.CATEGORY_MAPS
private const val JUEGOS = ApplicationInfo.CATEGORY_GAME
private const val FOTOS = ApplicationInfo.CATEGORY_IMAGE
private const val NOTICIAS = ApplicationInfo.CATEGORY_NEWS

val appsFalsas = listOf(
    AppFalsa("Ajustes", "com.falsa.ajustes", "settings_24px_filled", 0xFF5F6B7A, 0xFF3D4754),
    AppFalsa("Argenprop", "com.falsa.argenprop", "home_24px", 0xFFFF6B1A, 0xFFE8480C),
    AppFalsa("Banco Galicia", "com.falsa.galicia", "account_balance_24px", 0xFFFF8A00, 0xFFF26A00, categoria = PLATA),
    AppFalsa("Calculadora", "com.falsa.calculadora", "calculate_24px", 0xFF2E7D4F, categoria = PLATA),
    AppFalsa("Calendario", "com.falsa.calendario", "calendar_today_24px", 0xFFFFFFFF, tinta = 0xFF1A73E8.toInt(), categoria = PLATA),
    AppFalsa("Cámara", "com.falsa.camara", "photo_24px", 0xFFD93A5A, 0xFFB01E46, categoria = FOTOS),
    AppFalsa("Chrome", "com.falsa.chrome", "public_24px", 0xFFFFFFFF, tinta = 0xFF1A73E8.toInt()),
    AppFalsa("Contactos", "com.falsa.contactos", "person_24px_filled", 0xFFEF8B2C, 0xFFE0701A),
    AppFalsa("Cuenta DNI", "com.falsa.cuentadni", "credit_card_24px", 0xFF00A99D, 0xFF007D8A, categoria = PLATA),
    AppFalsa("Discord", "com.falsa.discord", "sports_esports_24px", 0xFF5865F2, 0xFF4450D8, categoria = SOCIAL),
    AppFalsa("Drive", "com.falsa.drive", "folder_24px", 0xFFFFFFFF, tinta = 0xFF188038.toInt(), categoria = PLATA),
    AppFalsa("Fortnite", "com.falsa.fortnite", "trophy_24px_filled", 0xFF7B3FE4, 0xFF3A6FF2, categoria = JUEGOS),
    AppFalsa("Fotos", "com.falsa.fotos", "local_florist_24px", 0xFFFFFFFF, tinta = 0xFFE8453C.toInt(), categoria = FOTOS),
    AppFalsa("Gmail", "com.falsa.gmail", "mail_24px", 0xFFFFFFFF, tinta = 0xFFD93025.toInt(), categoria = PLATA),
    AppFalsa("Grabadora", "com.falsa.grabadora", "radio_button_checked_24px", 0xFFE53935, categoria = AUDIO),
    AppFalsa("Instagram", "com.falsa.instagram", "favorite_24px", 0xFFE1306C, 0xFFF9A03F, categoria = SOCIAL),
    AppFalsa("Keep", "com.falsa.keep", "emoji_objects_24px_filled", 0xFFFBBC04, 0xFFF2A600, categoria = PLATA),
    AppFalsa("Maps", "com.falsa.maps", "location_on_24px_filled", 0xFFFFFFFF, tinta = 0xFF1E8E3E.toInt(), categoria = MAPAS),
    AppFalsa("Mensajes", "com.falsa.mensajes", "sms_24px", 0xFF1A73E8, 0xFF1257B8, categoria = SOCIAL),
    AppFalsa("Mercado Libre", "com.falsa.mercadolibre", "shopping_bag_24px", 0xFFFFE600, 0xFFFFD400, tinta = 0xFF2D3277.toInt()),
    AppFalsa("Mercado Pago", "com.falsa.mercadopago", "payments_24px", 0xFF00B1EA, 0xFF009EE3, categoria = PLATA),
    AppFalsa("Mi Argentina", "com.falsa.miargentina", "flag_24px_filled", 0xFF37BBED, 0xFF2C7FC4),
    AppFalsa("Naranja X", "com.falsa.naranjax", "credit_card_24px", 0xFFFF5000, 0xFFE63E00, categoria = PLATA),
    AppFalsa("Netflix", "com.falsa.netflix", "movie_24px", 0xFF1B1B1D, tinta = 0xFFE50914.toInt(), categoria = VIDEO),
    AppFalsa("PedidosYa", "com.falsa.pedidosya", "fastfood_24px", 0xFFEA044E, 0xFFD0003F),
    AppFalsa("Primicias Misiones", "com.falsa.primicias", "newspaper_24px", 0xFFB71C1C, categoria = NOTICIAS),
    AppFalsa("Rappi", "com.falsa.rappi", "moped_24px", 0xFFFF441F, 0xFFFF6A3D),
    AppFalsa("Reloj", "com.falsa.reloj", "schedule_24px", 0xFF3B3F4A, 0xFF22252C),
    AppFalsa("Samsung Health", "com.falsa.health", "fitness_center_24px", 0xFF12B886, 0xFF0B9A6E),
    AppFalsa("Solari Propiedades", "com.falsa.solari", "enterprise_24px_filled", 0xFF12355B, 0xFF0B2440, categoria = PLATA),
    AppFalsa("Spotify", "com.falsa.spotify", "music_note_24px", 0xFF1DB954, 0xFF159643, tinta = 0xFF0E1A12.toInt(), categoria = AUDIO),
    AppFalsa("Steam", "com.falsa.steam", "sports_esports_24px", 0xFF171A21, 0xFF2A475E, categoria = JUEGOS),
    AppFalsa("SUBE", "com.falsa.sube", "directions_bus_24px", 0xFF2A6EBB, 0xFF1D4E89, categoria = MAPAS),
    AppFalsa("Teléfono", "com.falsa.telefono", "call_24px", 0xFF2FB344, 0xFF1F8F33, categoria = SOCIAL),
    AppFalsa("Telegram", "com.falsa.telegram", "telegram", 0xFF2AABEE, 0xFF229ED9, categoria = SOCIAL),
    AppFalsa("TikTok", "com.falsa.tiktok", "play_circle_24px", 0xFF0B0B0F, 0xFF25252D, categoria = VIDEO),
    AppFalsa("Twitch", "com.falsa.twitch", "slideshow_24px", 0xFF9146FF, 0xFF772CE8, categoria = VIDEO),
    AppFalsa("Ualá", "com.falsa.uala", "attach_money_24px", 0xFF3564FD, 0xFFFF7BAC, categoria = PLATA),
    AppFalsa("Uber", "com.falsa.uber", "local_taxi_24px", 0xFF000000, 0xFF1F1F1F, categoria = MAPAS),
    AppFalsa("Waze", "com.falsa.waze", "navigation_20px", 0xFF33CCFF, 0xFF1FB5EA, tinta = 0xFF0D2B36.toInt(), categoria = MAPAS),
    AppFalsa("WhatsApp", "com.falsa.whatsapp", "sms_24px", 0xFF25D366, 0xFF1EBE57, categoria = SOCIAL),
    AppFalsa("YouTube", "com.falsa.youtube", "play_arrow_24px", 0xFFFF0033, 0xFFE0002D, categoria = VIDEO),
    AppFalsa("Zonaprop", "com.falsa.zonaprop", "home_24px", 0xFFFF6500, 0xFFF04E00),
    AppFalsa("1Password", "com.falsa.unpassword", "lock_24px", 0xFF0A2FA3, 0xFF145CF0),
)

private class FondoDegradado(private val desde: Int, private val hasta: Int) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(canvas: Canvas) {
        paint.shader = LinearGradient(
            bounds.left.toFloat(), bounds.top.toFloat(),
            bounds.right.toFloat(), bounds.bottom.toFloat(),
            desde, hasta, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(bounds, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.OPAQUE
}

private fun iconoDe(context: Context, app: AppFalsa): Drawable {
    val id = context.resources.getIdentifier(app.icono, "drawable", context.packageName)
    check(id != 0) { "No existe el dibujo ${app.icono} (app ${app.nombre})" }
    fun glifo(color: Int): Drawable {
        val dibujo = DrawableCompat.wrap(ContextCompat.getDrawable(context, id)!!.mutate())
        DrawableCompat.setTint(dibujo, color)
        // En un ícono adaptable la zona visible es el 66 % central.
        return InsetDrawable(dibujo, 0.31f)
    }
    return AdaptiveIconDrawable(
        FondoDegradado(app.color.toInt(), app.color2.toInt()),
        glifo(app.tinta),
        glifo(Color.WHITE),
    )
}

/** Instala [apps] en el Android simulado, con ícono, categoría y una sola actividad. */
fun instalarAppsFalsas(app: Application, apps: List<AppFalsa> = appsFalsas) {
    val pm = shadowOf(app.packageManager)
    val launcherApps = shadowOf(app.getSystemService(LauncherApps::class.java)) as ShadowLauncherApps
    val yo = Process.myUserHandle()

    apps.forEachIndexed { i, falsa ->
        val icono = 0x7f990000 + i
        val info = ApplicationInfo().apply {
            packageName = falsa.paquete
            name = falsa.nombre
            nonLocalizedLabel = falsa.nombre
            category = falsa.categoria
            icon = icono
            flags = ApplicationInfo.FLAG_INSTALLED
            enabled = true
            uid = 20000 + i
            sourceDir = "/data/app/${falsa.paquete}/base.apk"
            publicSourceDir = sourceDir
        }
        val actividad = ActivityInfo().apply {
            packageName = falsa.paquete
            name = "${falsa.paquete}.MainActivity"
            nonLocalizedLabel = falsa.nombre
            icon = icono
            exported = true
            enabled = true
            applicationInfo = info
        }
        pm.installPackage(PackageInfo().apply {
            packageName = falsa.paquete
            versionName = "1.0"
            applicationInfo = info
            activities = arrayOf(actividad)
        })
        pm.addDrawableResolution(falsa.paquete, icono, iconoDe(app, falsa))

        val estados = Class.forName("android.content.pm.IncrementalStatesInfo")
        val interno = ReflectionHelpers.callConstructor(
            Class.forName("android.content.pm.LauncherActivityInfoInternal"),
            ClassParameter.from(ActivityInfo::class.java, actividad),
            ClassParameter(
                estados,
                ReflectionHelpers.callConstructor(
                    estados,
                    ClassParameter.from(Boolean::class.javaPrimitiveType, false),
                    ClassParameter.from(Float::class.javaPrimitiveType, 1f),
                    ClassParameter.from(Long::class.javaPrimitiveType, 0L),
                ),
            ),
            ClassParameter.from(android.os.UserHandle::class.java, yo),
            ClassParameter.from(Boolean::class.javaPrimitiveType, false),
        )
        val lai = ReflectionHelpers.callConstructor(
            LauncherActivityInfo::class.java,
            ClassParameter.from(Context::class.java, app),
            ClassParameter(interno.javaClass, interno),
        )
        launcherApps.addActivity(yo, lai)
        launcherApps.setActivityEnabled(yo, ComponentName(falsa.paquete, actividad.name))
        launcherApps.addEnabledPackage(yo, falsa.paquete)
        launcherApps.addApplicationInfo(yo, falsa.paquete, info)
    }
    launcherApps.setHasShortcutHostPermission(true)
}
