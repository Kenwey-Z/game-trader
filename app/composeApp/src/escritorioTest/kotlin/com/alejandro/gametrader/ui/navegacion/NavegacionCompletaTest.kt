package com.alejandro.gametrader.ui.navegacion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.alejandro.gametrader.AlmacenSeguroFalso
import com.alejandro.gametrader.ContenedorApp
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.datos.local.BaseDatosLocal
import com.alejandro.gametrader.json
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.buzon_enviadas
import com.alejandro.gametrader.recursos.buzon_mensajes
import com.alejandro.gametrader.recursos.buzon_recibidas
import io.ktor.client.engine.mock.MockEngine
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertTrue

// Recorre la navegación entera como un usuario, en el ordenador (ventana ancha, menú lateral) y en el móvil (ventana
// estrecha, menú flotante): ninguna sección, pestaña ni pantalla secundaria puede dejar bloqueadas a las demás.
// La API falsa responde a todo con un error, así que cada pantalla enseña su estado de error: lo que se prueba es
// moverse entre pantallas, no sus datos
@OptIn(ExperimentalTestApi::class)
class NavegacionCompletaTest {

    private class CicloDeVida : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
    }

    private class AlmacenViewModels : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    private fun crearContenedor(): ContenedorApp {
        val baseDatos = Room.inMemoryDatabaseBuilder<BaseDatosLocal>().setDriver(BundledSQLiteDriver()).build()
        val api = MockEngine { json("""{"estado":404,"mensaje":"No existe"}""", HttpStatusCode.NotFound) }
        return ContenedorApp(baseDatos, api, AlmacenSeguroFalso())
    }

    // Dibuja la navegación principal, ejecuta la prueba y al acabar la quita (el entorno de pruebas no cierra bien su
    // ciclo de vida). La ventana de prueba mide 1024 px: en el ordenador pasa del ancho del menú lateral, y el móvil se
    // simula con una caja más estrecha
    private fun ComposeUiTest.conNavegacion(movil: Boolean, prueba: (NavHostController) -> Unit) {
        val contenedor = crearContenedor()
        lateinit var navegador: NavHostController
        var visible by mutableStateOf(true)
        setContent {
            val cicloDeVida = remember { CicloDeVida() }
            val viewModels = remember { AlmacenViewModels() }
            CompositionLocalProvider(
                LocalLifecycleOwner provides cicloDeVida,
                LocalViewModelStoreOwner provides viewModels,
                LocalContenedor provides contenedor,
            ) {
                navegador = rememberNavController()
                Box(if (movil) Modifier.width(ANCHO_MOVIL).fillMaxHeight() else Modifier.fillMaxSize()) {
                    if (visible) NavegacionPrincipal(navegador)
                }
            }
        }
        waitForIdle()
        prueba(navegador)
        visible = false
        waitForIdle()
    }

    // Pulsa el elemento como lo haría el usuario, en el hilo de la interfaz: la navegación del ordenador solo acepta
    // cambios desde ese hilo, que es por donde llegan los clics de verdad
    private fun ComposeUiTest.pulsar(nodo: SemanticsNodeInteraction) {
        val accion = nodo.fetchSemanticsNode().config[SemanticsActions.OnClick].action
        runOnIdle { accion?.invoke() }
        waitForIdle()
    }

    private fun ComposeUiTest.pulsarMenu(seccion: Seccion) = pulsar(onNodeWithTag(etiquetaMenu(seccion)))

    private fun ComposeUiTest.comprobarEn(navegador: NavHostController, seccion: Seccion) {
        val destino = runOnIdle { navegador.currentDestination }
        assertTrue(
            destino?.hierarchy?.any { it.hasRoute(seccion.ruta::class) } == true,
            "Se esperaba ${seccion.name} y se está en ${destino?.route}",
        )
    }

    private fun ComposeUiTest.pulsarPestana(texto: String) {
        val pestana = hasText(texto, substring = true) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        pulsar(onNode(pestana))
        onNode(pestana).assertIsSelected()
    }

    // En el menú solo se marca [seccion] (o ninguna, con null). En el ordenador, Ajustes solo se marca si [ajustes]
    private fun ComposeUiTest.comprobarMarcado(seccion: Seccion?, ajustes: Boolean = false, movil: Boolean) {
        for (otra in Seccion.entries) {
            val boton = onNodeWithTag(etiquetaMenu(otra))
            if (otra == seccion) boton.assertIsSelected() else boton.assertIsNotSelected()
        }
        if (!movil) onNodeWithTag(ETIQUETA_MENU_AJUSTES).apply { if (ajustes) assertIsSelected() else assertIsNotSelected() }
    }

    private fun ComposeUiTest.abrir(navegador: NavHostController, ruta: Any) {
        runOnIdle { navegador.abrir(ruta) }
        waitForIdle()
    }

    private fun ComposeUiTest.atras(navegador: NavHostController) {
        runOnIdle { navegador.popBackStack() }
        waitForIdle()
    }

    // De cualquier sección se llega a cualquier otra con el menú, y solo se marca en la que se está
    private fun ComposeUiTest.todasLasSecciones(movil: Boolean) = conNavegacion(movil) { navegador ->
        for (desde in Seccion.entries) {
            for (hasta in Seccion.entries) {
                pulsarMenu(desde)
                comprobarEn(navegador, desde)
                comprobarMarcado(desde, movil = movil)
                pulsarMenu(hasta)
                comprobarEn(navegador, hasta)
                comprobarMarcado(hasta, movil = movil)
            }
        }
    }

    // En el ordenador, en Ajustes y en las pantallas que se abren desde Ajustes solo se marca Ajustes, se haya entrado
    // desde la sección que sea
    private fun ComposeUiTest.ajustesSoloMarcaAjustes() = conNavegacion(movil = false) { navegador ->
        for (seccion in Seccion.entries) {
            pulsarMenu(seccion)
            pulsar(onNodeWithTag(ETIQUETA_MENU_AJUSTES))
            comprobarMarcado(null, ajustes = true, movil = false)
            abrir(navegador, RutaCambiarContrasena)
            comprobarMarcado(null, ajustes = true, movil = false)
            // Y al volver a una sección, se marca solo ella
            pulsarMenu(seccion)
            comprobarMarcado(seccion, movil = false)
        }
    }

    // Pulsar el Buzón estando en el Buzón lo deja como al abrirlo: en la pestaña Recibidas
    private fun ComposeUiTest.buzonPredeterminado(movil: Boolean) = conNavegacion(movil) { navegador ->
        val mensajes = runBlocking { getString(Res.string.buzon_mensajes) }
        val recibidas = runBlocking { getString(Res.string.buzon_recibidas) }
        pulsarMenu(Seccion.BUZON)
        pulsarPestana(mensajes)
        pulsarMenu(Seccion.BUZON)
        comprobarEn(navegador, Seccion.BUZON)
        onNode(hasText(recibidas, substring = true) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).assertIsSelected()
    }

    // Entrar muchas veces en las mismas pantallas no las apila: con volver atrás una vez se sale de ellas
    private fun ComposeUiTest.sinBuclesAlVolver(movil: Boolean) = conNavegacion(movil) { navegador ->
        pulsarMenu(Seccion.PERFIL)
        repeat(4) {
            abrir(navegador, RutaAjustes)
            abrir(navegador, RutaCambiarContrasena)
        }
        abrir(navegador, RutaAjustes)
        atras(navegador)
        comprobarEn(navegador, Seccion.PERFIL)

        pulsarMenu(Seccion.INICIO)
        repeat(4) {
            abrir(navegador, RutaPerfilPublico(5))
            abrir(navegador, RutaChat(5, "Marcos"))
        }
        atras(navegador)
        atras(navegador)
        comprobarEn(navegador, Seccion.INICIO)
    }

    // En el Buzón se pasa de cualquier pestaña a cualquier otra, también después de salir y volver a la sección
    private fun ComposeUiTest.pestanasDelBuzon(movil: Boolean) = conNavegacion(movil) { navegador ->
        val pestanas = runBlocking {
            listOf(getString(Res.string.buzon_mensajes), getString(Res.string.buzon_recibidas), getString(Res.string.buzon_enviadas))
        }
        pulsarMenu(Seccion.BUZON)
        comprobarEn(navegador, Seccion.BUZON)
        repeat(2) {
            for (desde in pestanas) for (hasta in pestanas) {
                pulsarPestana(desde)
                pulsarPestana(hasta)
            }
            pulsarMenu(Seccion.INICIO)
            pulsarMenu(Seccion.BUZON)
        }
    }

    // Desde una pantalla secundaria (Ajustes) se sigue pudiendo ir a todas las secciones. En el ordenador el menú
    // sigue a la vista y se pulsa directamente; en el móvil se esconde, así que primero se vuelve atrás
    private fun ComposeUiTest.pantallaSecundaria(movil: Boolean) = conNavegacion(movil) { navegador ->
        for (seccion in Seccion.entries) {
            pulsarMenu(seccion)
            runOnIdle { navegador.navigate(RutaAjustes) }
            waitForIdle()
            if (movil) {
                runOnIdle { navegador.popBackStack() }
                waitForIdle()
                comprobarEn(navegador, seccion)
            } else {
                val otra = Seccion.entries[(seccion.ordinal + 1) % Seccion.entries.size]
                pulsarMenu(otra)
                comprobarEn(navegador, otra)
            }
            for (hasta in Seccion.entries) {
                pulsarMenu(hasta)
                comprobarEn(navegador, hasta)
            }
        }
    }

    @Test fun ordenador_todas_las_secciones() = runComposeUiTest { todasLasSecciones(movil = false) }
    @Test fun ordenador_pestanas_del_buzon() = runComposeUiTest { pestanasDelBuzon(movil = false) }
    @Test fun ordenador_pantalla_secundaria() = runComposeUiTest { pantallaSecundaria(movil = false) }
    @Test fun movil_todas_las_secciones() = runComposeUiTest { todasLasSecciones(movil = true) }
    @Test fun movil_pestanas_del_buzon() = runComposeUiTest { pestanasDelBuzon(movil = true) }
    @Test fun movil_pantalla_secundaria() = runComposeUiTest { pantallaSecundaria(movil = true) }
    @Test fun ordenador_ajustes_solo_marca_ajustes() = runComposeUiTest { ajustesSoloMarcaAjustes() }
    @Test fun ordenador_buzon_predeterminado() = runComposeUiTest { buzonPredeterminado(movil = false) }
    @Test fun movil_buzon_predeterminado() = runComposeUiTest { buzonPredeterminado(movil = true) }
    @Test fun ordenador_sin_bucles_al_volver() = runComposeUiTest { sinBuclesAlVolver(movil = false) }
    @Test fun movil_sin_bucles_al_volver() = runComposeUiTest { sinBuclesAlVolver(movil = true) }

    private companion object {
        val ANCHO_MOVIL = 420.dp
    }
}
