package de.mm20.launcher2.pruebas

import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import de.mm20.launcher2.preferences.AppDrawerStyle
import de.mm20.launcher2.preferences.ui.SearchUiSettings
import de.mm20.launcher2.preferences.ui.UiSettings
import org.junit.Test

/**
 * Una captura por pantalla, en claro y en oscuro. Se piden por nombre:
 *   herramientas/capturas.sh inicio
 */
@OptIn(ExperimentalTestApi::class)
class Capturas : PruebaDePantalla() {
    @Test
    fun inicio() {
        abrirInicio()
        capturaClaroYOscuro("inicio")
    }

    @Test
    fun inicioFondoClaro() {
        Fondo.actual = Fondo.Claro
        abrirInicio()
        capturaClaroYOscuro("inicioFondoClaro")
    }

    @Test
    fun inicioConWidgets() {
        ponerClima(); ponerMusica(); ponerWidgets()
        traer<UiSettings>().setHomeScreenWidgets(true)
        abrirInicio()
        capturaClaroYOscuro("inicioConWidgets")
        regla.onRoot().performTouchInput { swipeUp() }
        avanzar(1500)
        capturaClaroYOscuro("inicioConWidgets2")
    }

    /** Pantalla de widgets: se abre deslizando hacia arriba. */
    @Test
    fun widgets() {
        ponerClima(); ponerMusica(); ponerWidgets()
        abrirInicio()
        regla.onRoot().performTouchInput { swipeUp() }
        avanzar(1500)
        capturaClaroYOscuro("widgets")
        regla.onRoot().performTouchInput {
            swipe(Offset(centerX, bottom * 0.75f), Offset(centerX, bottom * 0.28f), 400)
        }
        avanzar(1500)
        capturaClaroYOscuro("widgetsMedio")
        regla.onRoot().performTouchInput { swipeUp() }
        avanzar(1500)
        capturaClaroYOscuro("widgets2")
    }

    /** Cajón de apps en cuadrícula. */
    @Test
    fun cajon() {
        abrirInicio()
        regla.onRoot().performTouchInput { swipeDown() }
        avanzar(1500)
        capturaClaroYOscuro("cajon")
        regla.onRoot().performTouchInput { swipeUp() }
        avanzar(1500)
        capturaClaroYOscuro("cajon2")
    }

    @Test
    fun busqueda() {
        abrirInicio()
        regla.onRoot().performTouchInput { swipeDown() }
        avanzar(1500)
        regla.onAllNodes(hasSetTextAction()).onFirst().performTextInput("me")
        avanzar(1500)
        capturaClaroYOscuro("busqueda")
    }

    /** Cajón de apps en lista, con abecedario. */
    @Test
    fun lista() {
        traer<SearchUiSettings>().setAppDrawerStyle(AppDrawerStyle.Niagara)
        abrirInicio()
        regla.onRoot().performTouchInput { swipeDown() }
        avanzar(1500)
        capturaClaroYOscuro("lista")
    }

    @Test
    fun ajustes() {
        abrirAjustes()
        capturaClaroYOscuro("ajustes")
    }
}

/**
 * Todas las pantallas de Ajustes, una por una. Son casi cien capturas: van repartidas en cuatro
 * clases para que Gradle las saque de a dos a la vez.
 */
@OptIn(ExperimentalTestApi::class)
abstract class AjustesTodos(private val oscuro: Boolean, private val parte: Int) : PruebaDePantalla() {
    @Test
    fun ajustesTodos() {
        abrirAjustes()
        modo(oscuro)
        rutasDeAjustes.toList().filterIndexed { i, _ -> i % 2 == parte }.forEach { (nombre, ruta) ->
            irA(ruta)
            captura("ajustes-$nombre-${if (oscuro) "oscuro" else "claro"}")
        }
    }

    /** Hoja para editar el reloj, desde Ajustes > Pantalla de inicio. */
    @Test
    fun editorReloj() {
        abrirAjustes()
        irA(rutasDeAjustes.getValue("homescreen"))
        regla.onNodeWithText("Reloj").performClick()
        avanzar(1500)
        capturaClaroYOscuro("editorReloj")
        regla.onAllNodes(isRoot()).onLast().performTouchInput { swipeUp() }
        avanzar(1500)
        capturaClaroYOscuro("editorReloj2")
    }

    /** Los estilos de la portada de Ajustes, corriendo la fila. */
    @Test
    fun ajustesEstilos() {
        abrirAjustes()
        for (i in 1..2) {
            regla.onRoot().performTouchInput {
                val y = height * 0.3f
                swipe(Offset(right * 0.95f, y), Offset(right * 0.05f, y), 500)
            }
            avanzar(1200)
            captura("ajustesEstilos$i")
        }
    }
}

class AjustesTodosClaro1 : AjustesTodos(false, 0)
class AjustesTodosClaro2 : AjustesTodos(false, 1)
class AjustesTodosOscuro1 : AjustesTodos(true, 0)
class AjustesTodosOscuro2 : AjustesTodos(true, 1)
