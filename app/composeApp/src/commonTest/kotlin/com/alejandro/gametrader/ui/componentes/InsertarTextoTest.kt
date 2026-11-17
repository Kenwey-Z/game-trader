package com.alejandro.gametrader.ui.componentes

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// El emoticono elegido se pone donde está el cursor, sin pasarse del máximo
class InsertarTextoTest {

    @Test
    fun `se pone en el cursor y el cursor queda detras`() {
        val resultado = insertarTexto(TextFieldValue("Hola qué tal", TextRange(4)), "😀", 100)!!
        assertEquals("Hola😀 qué tal", resultado.text)
        assertEquals(TextRange(6), resultado.selection)
    }

    @Test
    fun `sustituye lo seleccionado`() {
        val resultado = insertarTexto(TextFieldValue("Me gusta", TextRange(3, 8)), "❤️", 100)!!
        assertEquals("Me ❤️", resultado.text)
    }

    @Test
    fun `si no cabe no se pone`() {
        assertNull(insertarTexto(TextFieldValue("abc", TextRange(3)), "😀", 4))
    }
}
