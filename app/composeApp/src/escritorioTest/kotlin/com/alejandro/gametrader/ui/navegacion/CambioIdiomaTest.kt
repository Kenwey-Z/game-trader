package com.alejandro.gametrader.ui.navegacion

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.alejandro.gametrader.ui.plataforma.ConIdioma
import kotlin.test.Test

// Cambiar el idioma en Ajustes no puede devolver a Inicio. En el ordenador, ConIdioma vuelve a dibujar toda la app;
// como la navegación se crea fuera (igual que en App), se sigue en la misma pantalla
@OptIn(ExperimentalTestApi::class)
class CambioIdiomaTest {

    // La navegación necesita un ciclo de vida en marcha, como el de una ventana de verdad
    private class CicloDeVida : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
    }

    @Test
    fun al_cambiar_el_idioma_se_sigue_en_la_misma_pantalla() = runComposeUiTest {
        var idioma by mutableStateOf<String?>("es")
        var visible by mutableStateOf(true)
        setContent {
            val cicloDeVida = remember { CicloDeVida() }
            CompositionLocalProvider(LocalLifecycleOwner provides cicloDeVida) {
                val navegador = rememberNavController()
                if (visible) {
                    ConIdioma(idioma) {
                        NavHost(navegador, startDestination = "inicio") {
                            composable("inicio") { Text("Inicio") }
                            composable("ajustes") { Text("Ajustes") }
                        }
                    }
                }
                // Se abre Ajustes nada más empezar
                LaunchedEffect(Unit) { navegador.navigate("ajustes") }
            }
        }
        waitForIdle()
        onNodeWithText("Ajustes").assertIsDisplayed()

        idioma = "gl"
        waitForIdle()
        onNodeWithText("Ajustes").assertIsDisplayed()

        // Se quita la navegación antes de cerrar la prueba (el entorno de pruebas no cierra bien su ciclo de vida)
        visible = false
        waitForIdle()
    }
}
