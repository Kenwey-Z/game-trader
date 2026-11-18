package com.alejandro.gametrader.ui.componentes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import kotlin.test.Test
import kotlin.test.assertEquals

// En el ordenador, Enter envía el mensaje y Mayús+Enter baja de línea
@OptIn(ExperimentalTestApi::class)
class CampoEscribirTest {

    // Lo que mira la prueba: el texto del campo y cuántas veces se ha enviado
    private class Estado(textoInicial: String) {
        var texto by mutableStateOf(textoInicial)
        var envios = 0
    }

    // Dibuja el campo y lo enfoca, como al pulsar en él
    private fun ComposeUiTest.dibujar(estado: Estado) {
        setContent {
            CampoEscribir(
                texto = estado.texto,
                textoVacio = "Escribe",
                descripcionEnviar = "Enviar",
                enviando = false,
                error = null,
                alCambiar = { estado.texto = it },
                alEnviar = { estado.envios++ },
                maximo = 100,
            )
        }
        onNode(hasSetTextAction()).performClick()
    }

    @Test
    fun enter_envia_el_mensaje() = runComposeUiTest {
        val estado = Estado("Hola")
        dibujar(estado)
        onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Enter) }
        assertEquals(1, estado.envios)
        assertEquals("Hola", estado.texto)
    }

    @Test
    fun mayusculas_y_enter_baja_de_linea_sin_enviar() = runComposeUiTest {
        val estado = Estado("Hola")
        dibujar(estado)
        onNode(hasSetTextAction()).performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Enter) } }
        waitForIdle()
        assertEquals(0, estado.envios)
        assertEquals("Hola\n", estado.texto)
    }

    @Test
    fun enter_con_el_campo_vacio_no_envia_ni_baja_de_linea() = runComposeUiTest {
        val estado = Estado("")
        dibujar(estado)
        onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(0, estado.envios)
        assertEquals("", estado.texto)
    }
}
