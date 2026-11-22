package com.alejandro.gametrader.ui.tema

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

// Windows guarda los colores de la barra de título al revés que Compose (azul, verde, rojo)
class BarraTituloTest {

    @Test
    fun `el color se pasa a Windows con el rojo y el azul cambiados`() {
        assertEquals(0x00332211, colorWindows(Color(0xFF112233)))
        assertEquals(0x002B2623, colorWindows(FondoOscuro))
    }
}
