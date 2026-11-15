package com.alejandro.gametrader.modelo

import kotlin.test.Test
import kotlin.test.assertEquals

// Búsquedas recientes: la última va primero, no se repiten, como mucho 10 y las vacías no cuentan
class BusquedasTest {

    @Test
    fun `la nueva va la primera`() {
        assertEquals(listOf("zelda", "mario"), anadirBusqueda(listOf("mario"), "zelda"))
    }

    @Test
    fun `si ya estaba se sube en vez de repetirse, aunque cambien las mayusculas`() {
        assertEquals(listOf("Mario", "zelda"), anadirBusqueda(listOf("zelda", "mario"), " Mario "))
    }

    @Test
    fun `como mucho se guardan 10`() {
        val diez = (1..10).map { "busqueda $it" }

        val resultado = anadirBusqueda(diez, "nueva")

        assertEquals(MAXIMO_BUSQUEDAS_RECIENTES, resultado.size)
        assertEquals("nueva", resultado.first())
        assertEquals("busqueda 9", resultado.last())
    }

    @Test
    fun `una busqueda en blanco no se guarda`() {
        assertEquals(listOf("mario"), anadirBusqueda(listOf("mario"), "   "))
    }
}
