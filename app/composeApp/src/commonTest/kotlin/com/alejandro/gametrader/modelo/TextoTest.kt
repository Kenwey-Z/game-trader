package com.alejandro.gametrader.modelo

import kotlin.test.Test
import kotlin.test.assertEquals

// Recortar y sacar la inicial sin partir un emoticono por la mitad
class TextoTest {

    @Test
    fun `un texto que cabe no cambia`() {
        assertEquals("Hola 😀", "Hola 😀".recortar(10))
    }

    @Test
    fun `si el corte cae en medio de un emoticono se deja fuera entero`() {
        // "ab😀" son 4 caracteres de Kotlin: cortar a 3 partiría el emoticono
        assertEquals("ab", "ab😀".recortar(3))
        assertEquals("ab😀", "ab😀".recortar(4))
    }

    @Test
    fun `no se separa un emoticono de su tono de piel ni de su variante`() {
        assertEquals("ok ", "ok 👍🏽".recortar(5))
        assertEquals("ok ", "ok ❤️".recortar(4))
    }

    @Test
    fun `un emoticono compuesto no se corta en medio`() {
        val familia = "👨‍👩‍👧"
        assertEquals("a", ("a" + familia).recortar(5))
    }

    @Test
    fun `la inicial es la primera letra o el emoticono entero`() {
        assertEquals("L", " Laura".primerSimbolo())
        assertEquals("😀", "😀 Pepe".primerSimbolo())
        assertEquals("👍🏽", "👍🏽".primerSimbolo())
        assertEquals("👨‍👩‍👧", "👨‍👩‍👧 familia".primerSimbolo())
        assertEquals("", "  ".primerSimbolo())
    }
}
