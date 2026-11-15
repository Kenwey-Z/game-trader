package com.alejandro.gametrader.ui.componentes

import kotlin.test.Test
import kotlin.test.assertEquals

// Filtro de los desplegables: por el nombre o por el fabricante, sin distinguir mayúsculas
class DesplegableTest {

    private val plataformas = listOf(
        OpcionDesplegable(1L, "PlayStation", "Sony"),
        OpcionDesplegable(2L, "PlayStation 2", "Sony"),
        OpcionDesplegable(3L, "Nintendo 64", "Nintendo"),
        OpcionDesplegable(4L, "Mega Drive", "Sega"),
    )

    @Test
    fun `sin filtro se ven todas`() {
        assertEquals(plataformas, filtrarOpciones(plataformas, "  "))
    }

    @Test
    fun `filtra por el nombre sin distinguir mayusculas`() {
        assertEquals(listOf(1L, 2L), filtrarOpciones(plataformas, "play").map { it.valor })
    }

    @Test
    fun `tambien filtra por el fabricante`() {
        assertEquals(listOf(4L), filtrarOpciones(plataformas, "sega").map { it.valor })
    }
}
