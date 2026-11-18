package com.alejandro.gametrader.ui.navegacion

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlin.test.Test

// El menú lateral del ordenador se ve también en las pantallas secundarias. Pulsar una sección desde ellas tiene que
// llevar a la pantalla principal de esa sección, y no quedarse en la pantalla secundaria
@OptIn(ExperimentalTestApi::class)
class MenuSeccionesTest {

    // La navegación necesita un ciclo de vida en marcha, como el de una ventana de verdad
    private class CicloDeVida : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
    }

    // Dibuja dos secciones y Ajustes como pantalla secundaria, ejecuta la prueba con su navegador y al acabar quita la
    // navegación (el entorno de pruebas no cierra bien su ciclo de vida)
    private fun ComposeUiTest.conNavegacion(prueba: (NavHostController) -> Unit) {
        lateinit var navegador: NavHostController
        var visible by mutableStateOf(true)
        setContent {
            val cicloDeVida = remember { CicloDeVida() }
            CompositionLocalProvider(LocalLifecycleOwner provides cicloDeVida) {
                navegador = rememberNavController()
                if (visible) {
                    NavHost(navegador, startDestination = RutaInicio) {
                        composable<RutaInicio> { Text("Inicio") }
                        composable<RutaFavoritos> { Text("Favoritos") }
                        composable<RutaAjustes> { Text("Ajustes") }
                    }
                }
            }
        }
        waitForIdle()
        prueba(navegador)
        visible = false
        waitForIdle()
    }

    @Test
    fun pulsar_la_seccion_abierta_desde_una_pantalla_secundaria_vuelve_a_ella() = runComposeUiTest {
        conNavegacion { navegador ->
            runOnIdle { navegador.navigate(RutaAjustes) }
            onNodeWithText("Ajustes").assertIsDisplayed()

            runOnIdle { navegador.irASeccion(Seccion.INICIO) }
            onNodeWithText("Inicio").assertIsDisplayed()
        }
    }

    @Test
    fun volver_a_una_seccion_que_se_dejo_en_una_pantalla_secundaria_abre_la_seccion() = runComposeUiTest {
        conNavegacion { navegador ->
            runOnIdle { navegador.navigate(RutaAjustes) }
            runOnIdle { navegador.irASeccion(Seccion.FAVORITOS) }
            onNodeWithText("Favoritos").assertIsDisplayed()

            runOnIdle { navegador.irASeccion(Seccion.INICIO) }
            onNodeWithText("Inicio").assertIsDisplayed()
        }
    }
}
