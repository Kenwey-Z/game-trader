package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.model.Completitud
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.RegionJuego
import com.alejandro.gametrader.api.model.completitud
import kotlin.test.Test
import kotlin.test.assertEquals

// Ficha retro: la etiqueta de completitud sale de la conservación, la caja y el manual, y viaja en la respuesta
class FichaRetroTest {

    @Test
    fun `sin abrir es precintado aunque no se marque la caja`() {
        assertEquals(Completitud.PRECINTADO, completitud(EstadoConservacion.SIN_ABRIR, incluyeCaja = false, incluyeManual = false))
    }

    @Test
    fun `con caja y manual es completo, solo con caja es con caja, y sin caja es suelto`() {
        assertEquals(Completitud.COMPLETO, completitud(EstadoConservacion.BUENO, incluyeCaja = true, incluyeManual = true))
        assertEquals(Completitud.CON_CAJA, completitud(EstadoConservacion.BUENO, incluyeCaja = true, incluyeManual = false))
        assertEquals(Completitud.SUELTO, completitud(EstadoConservacion.BUENO, incluyeCaja = false, incluyeManual = true))
    }

    @Test
    fun `la respuesta del anuncio lleva su region, sus insertos y su completitud`() {
        val anuncio = anuncioDeLaura().apply {
            incluyeCaja = true
            incluyeManual = true
            incluyeInsertos = true
            region = RegionJuego.PAL_ESP
        }

        val respuesta = anuncio.toResponse()

        assertEquals(RegionJuego.PAL_ESP, respuesta.region)
        assertEquals(true, respuesta.incluyeInsertos)
        assertEquals(Completitud.COMPLETO, respuesta.completitud)
    }
}
