package de.mm20.launcher2.pruebas

import android.content.pm.LauncherApps
import android.os.Process
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import de.mm20.launcher2.applications.AppRepository
import de.mm20.launcher2.preferences.AppDrawerStyle
import de.mm20.launcher2.preferences.ui.SearchUiSettings
import de.mm20.launcher2.preferences.ui.UiSettings
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.settings.icons.IconsSettingsRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.PuenteRobolectric
import org.robolectric.shadows.ShadowLauncherApps
import kotlin.random.Random

/** Fallas que ya aparecieron una vez: si vuelven, estas pruebas avisan. */
class Funciona : PruebaDePantalla() {

    private fun abrirCajon() {
        regla.onRoot().performTouchInput { swipeDown() }
        avanzar(1500)
    }

    @Test
    fun elCajonSigueAbiertoAlCambiarDeModo() {
        abrirInicio()
        modo(oscuro = false)
        abrirCajon()
        regla.onNodeWithText("Fortnite").assertIsDisplayed()
        modo(oscuro = true)
        regla.onNodeWithText("Fortnite").assertIsDisplayed()
    }

    /** Antes quedaba el teclado abierto sobre el inicio y lo que se escribía no mostraba nada. */
    @Test
    fun tocarBuscarMientrasSeCierraLoVuelveAAbrir() {
        val inicio = abrirInicio()
        for (demora in listOf(32L, 96L, 160L, 256L)) {
            abrirCajon()
            regla.onNodeWithText("Fortnite").assertIsDisplayed()
            // Se cierra con el dedo: vuelve al inicio con una animación
            regla.onRoot().performTouchInput { swipeDown(startY = height * .4f, endY = height * .7f) }
            avanzar(demora)
            regla.onAllNodes(hasSetTextAction()).onFirst().performTouchInput { click() }
            avanzar(1500)
            captura("buscar-mientras-cierra-$demora")
            regla.onNodeWithText("Fortnite").assertIsDisplayed()
            inicio.runOnUiThread { inicio.onBackPressedDispatcher.onBackPressed() }
            avanzar(1500)
        }
    }

    /** Apoyar el dedo corta la animación: el buscador tiene que quedar del todo abierto o cerrado. */
    @Test
    fun cortarLaAnimacionDelBuscadorNoLoDejaAMedias() {
        val inicio = abrirInicio()
        fun barra() = regla.onAllNodes(hasSetTextAction()).onFirst()
        fun arrastreCorto() = regla.onRoot().performTouchInput {
            down(center)
            repeat(6) { moveBy(Offset(0f, 14f), 40) }
            up()
        }
        val fallas = mutableListOf<String>()
        fun revisar(caso: String) {
            avanzar(2000)
            captura("cortar-$caso")
            val abierto = regla.onAllNodes(hasText("Fortnite")).fetchSemanticsNodes()
                .any { it.boundsInRoot.height > 0 && it.boundsInRoot.left < 1080 }
            val nodo = barra().fetchSemanticsNode().config
            val conFoco = nodo[SemanticsProperties.Focused]
            val texto = nodo[SemanticsProperties.EditableText].text
            if (!abierto && (conFoco || texto.isNotEmpty())) {
                fallas += "$caso: en el inicio, con foco=$conFoco y texto='$texto'"
            }
            inicio.runOnUiThread { inicio.onBackPressedDispatcher.onBackPressed() }
            avanzar(1500)
        }
        for (demora in listOf(16L, 48L, 96L)) {
            barra().performTouchInput { click() }
            avanzar(demora)
            arrastreCorto()
            revisar("abriendo-$demora")

            abrirCajon()
            barra().performTextInput("te")
            avanzar(500)
            regla.onRoot().performTouchInput { swipeDown(startY = height * .4f, endY = height * .7f) }
            avanzar(demora)
            arrastreCorto()
            revisar("cerrando-$demora")
        }
        assertTrue(fallas.joinToString("\n"), fallas.isEmpty())
    }

    @Test
    fun laListaSeCierraConAtrasYConInicio() {
        traer<SearchUiSettings>().setAppDrawerStyle(AppDrawerStyle.Niagara)
        val inicio = abrirInicio()
        fun lista() = regla.onAllNodes(hasContentDescription(app.getString(R.string.niagara_close)))
            .fetchSemanticsNodes().isNotEmpty()
        repeat(3) { vuelta ->
            abrirCajon()
            assertTrue("vuelta $vuelta: la lista no abrió", lista())
            inicio.runOnUiThread { inicio.onBackPressedDispatcher.onBackPressed() }
            avanzar(1500)
            assertTrue("vuelta $vuelta: la lista no cerró con atrás", !lista())
            abrirCajon()
            assertTrue("vuelta $vuelta: la lista no volvió a abrir", lista())
            tocarInicio()
            assertTrue("vuelta $vuelta: la lista no cerró con inicio", !lista())
        }
    }

    /** Un deslizamiento corto y rápido hacia arriba alcanza para abrir los widgets. */
    @Test
    fun deslizarHaciaArribaAbreLosWidgets() {
        abrirInicio()
        repeat(4) { vuelta ->
            regla.onRoot().performTouchInput {
                swipe(Offset(centerX, 1700f), Offset(centerX, 700f), durationMillis = 220)
            }
            avanzar(1500)
            assertTrue(
                "vuelta $vuelta: no abrió",
                regla.onAllNodes(hasText("Editar widgets")).fetchSemanticsNodes()
                    .any { it.boundsInRoot.height > 0 && it.boundsInRoot.top < 2000 }
            )
            tocarInicio()
            assertTrue(
                "vuelta $vuelta: no cerró con inicio",
                regla.onAllNodes(hasText("Editar widgets")).fetchSemanticsNodes()
                    .none { it.boundsInRoot.left < 1080 && it.boundsInRoot.height > 0 && it.boundsInRoot.top < 2000 }
            )
        }
    }

    @Test
    fun laBarraMuestraElValorGuardado() {
        traer<UiSettings>().setGridColumnCount(8)
        abrirAjustes(IconsSettingsRoute)
        val valores = regla.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
        ).fetchSemanticsNodes().map {
            it.config[SemanticsProperties.ProgressBarRangeInfo].let { b: ProgressBarRangeInfo -> b.current }
        }
        assertTrue("Las barras muestran $valores y ninguna dice 8", 8f in valores)
    }

    @Test
    fun unaAppActualizadaNoSeRepite() {
        val repo = traer<AppRepository>()
        fun apps() = runBlocking { repo.findMany().first() }
        esperarHasta("que carguen las apps") { apps().size == appsFalsas.size }
        val launcherApps = shadowOf(app.getSystemService(LauncherApps::class.java)) as ShadowLauncherApps
        launcherApps.notifyPackageAdded(appsFalsas.first().paquete)
        avanzar(500)
        assertEquals(appsFalsas.size, apps().size)
        assertEquals(appsFalsas.size, apps().distinctBy { it.key }.size)
    }

    @Test
    fun buscarIgnoraLosAcentos() {
        abrirInicio()
        abrirCajon()
        regla.onAllNodes(hasSetTextAction()).onFirst().performTextInput("telefono")
        avanzar(1500)
        regla.onAllNodes(hasText("Teléfono")).onFirst().assertIsDisplayed()
    }

    /** Al cambiar los resultados, ninguna casilla puede mostrar ni un cuadro el ícono de otra app. */
    @Test
    fun cadaNombreTieneSuIconoMientrasSeEscribe() {
        // Solo la cuadrícula: sin la tarjeta grande, que tiene el ícono al costado del nombre, y
        // con la barra arriba, para que no tape la última fila.
        traer<SearchUiSettings>().setBestMatchCard(false)
        traer<UiSettings>().setBottomSearchBar(false)
        abrirInicio()
        abrirCajon()
        val nombres = appsFalsas.map { it.nombre }

        /** Nombre a la vista -> color promedio de su ícono. */
        fun iconos(): Map<String, List<Int>> {
            // Primero los nombres: leerlos puede terminar de acomodar la pantalla.
            fun lugares() = nombres.associateWith { nombre ->
                regla.onAllNodes(hasText(nombre)).fetchSemanticsNodes()
                    .map { it.boundsInRoot }.singleOrNull { it.height > 0 && it.left >= 0 }
            }
            val lugares = lugares()
            val pantalla = PuenteRobolectric.dibujar(actividad.window.decorView)
            if (lugares() != lugares) return emptyMap()
            val densidad = app.resources.displayMetrics.density
            return nombres.mapNotNull { nombre ->
                val b = lugares[nombre] ?: return@mapNotNull null
                val x = b.center.x.toInt()
                val y = (b.top + 28 * densidad).toInt()
                val r = (14 * densidad).toInt()
                if (y - r < 0 || y + r >= pantalla.height || x + r >= pantalla.width) return@mapNotNull null
                val puntos = (-r..r step 4).flatMap { dx -> (-r..r step 4).map { dy -> pantalla.getPixel(x + dx, y + dy) } }
                nombre to listOf(
                    puntos.sumOf { android.graphics.Color.red(it) } / puntos.size,
                    puntos.sumOf { android.graphics.Color.green(it) } / puntos.size,
                    puntos.sumOf { android.graphics.Color.blue(it) } / puntos.size,
                )
            }.toMap()
        }
        fun List<Int>.lejosDe(otro: List<Int>) = zip(otro).sumOf { (a, b) -> kotlin.math.abs(a - b) }

        val barra = regla.onAllNodes(hasSetTextAction()).onFirst()
        barra.performTextReplacement("a")
        avanzar(2000)
        val propios = iconos().toMutableMap()
        barra.performTextReplacement("e")
        avanzar(2000)
        propios += iconos()

        val cambiados = mutableSetOf<String>()
        var revisados = 0
        for (texto in listOf("a", "e", "m", "e", "a")) {
            barra.performTextReplacement(texto)
            repeat(25) { cuadro ->
                avanzar(16)
                for ((nombre, color) in iconos()) {
                    val propio = propios[nombre] ?: continue
                    revisados++
                    val ajeno = propios.filterKeys { it != nombre }.minBy { color.lejosDe(it.value) }
                    if (color.lejosDe(propio) > 60 && color.lejosDe(ajeno.value) < 6) {
                        cambiados += "'$texto' cuadro $cuadro: $nombre con el ícono de ${ajeno.key}"
                    }
                }
            }
        }
        println("ICONOS revisados: $revisados, cambiados: ${cambiados.size}")
        assertTrue("Se revisaron pocos: $revisados", revisados > 100)
        assertTrue(cambiados.joinToString("\n"), cambiados.isEmpty())
    }

    /** Dibuja cada letra con pulso tembloroso y revisa que la reconozca. */
    @Test
    fun reconoceLasLetrasDibujadas() {
        val clase = Class.forName("de.mm20.launcher2.ui.launcher.niagara.LetterRecognizer")
        val reconocedor = clase.getField("INSTANCE").get(null)
        val reconocer = clase.getMethod("recognize", List::class.java)
        val azar = Random(7)
        var ancho = 260.0
        fun trazo(vararg puntos: Pair<Double, Double>): List<Offset> =
            puntos.toList().zipWithNext().flatMap { (a, b) ->
                (0..11).map { i ->
                    val t = i / 12.0
                    Offset(
                        (300 + ancho * (a.first + (b.first - a.first) * t) + azar.nextDouble(-9.0, 9.0)).toFloat(),
                        (150 + 380 * (a.second + (b.second - a.second) * t) + azar.nextDouble(-9.0, 9.0)).toFloat(),
                    )
                }
            }
        fun letras() = mapOf(
            'A' to listOf(trazo(0.0 to 1.0, .5 to 0.0, 1.0 to 1.0), trazo(.2 to .6, .8 to .6)),
            'C' to listOf(trazo(1.0 to .15, .6 to 0.0, .15 to .2, 0.0 to .5, .15 to .85, .6 to 1.0, 1.0 to .85)),
            'E' to listOf(trazo(0.0 to 0.0, 0.0 to 1.0), trazo(0.0 to 0.0, .9 to 0.0), trazo(0.0 to .5, .7 to .5), trazo(0.0 to 1.0, .9 to 1.0)),
            'I' to listOf(trazo(.5 to 0.0, .5 to 1.0)),
            'L' to listOf(trazo(0.0 to 0.0, 0.0 to 1.0, .8 to 1.0)),
            'M' to listOf(trazo(0.0 to 1.0, 0.0 to 0.0, .5 to .6, 1.0 to 0.0, 1.0 to 1.0)),
            'N' to listOf(trazo(0.0 to 1.0, 0.0 to 0.0, 1.0 to 1.0, 1.0 to 0.0)),
            'S' to listOf(trazo(.9 to .1, .5 to 0.0, .1 to .2, .5 to .5, .9 to .75, .5 to 1.0, .05 to .9)),
            'T' to listOf(trazo(0.0 to 0.0, 1.0 to 0.0), trazo(.5 to 0.0, .5 to 1.0)),
            'V' to listOf(trazo(0.0 to 0.0, .5 to 1.0, 1.0 to 0.0)),
            'W' to listOf(trazo(0.0 to 0.0, .25 to 1.0, .5 to .3, .75 to 1.0, 1.0 to 0.0)),
            'Z' to listOf(trazo(0.0 to 0.0, 1.0 to 0.0, 0.0 to 1.0, 1.0 to 1.0)),
        )
        val errores = mutableListOf<String>()
        var total = 0
        for (a in listOf(180.0, 260.0, 380.0, 460.0)) repeat(5) {
            ancho = a
            for ((letra, trazos) in letras()) {
                total++
                val leida = reconocer.invoke(reconocedor, trazos)
                if (leida != letra) errores += "$letra->$leida (ancho $a)"
            }
        }
        println("LETRAS ${errores.size} errores de $total: $errores")
        assertTrue("${errores.size} errores de $total: $errores", errores.size <= total / 50)
    }
}
