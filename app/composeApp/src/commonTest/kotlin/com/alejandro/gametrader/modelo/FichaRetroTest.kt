package com.alejandro.gametrader.modelo

import kotlin.test.Test
import kotlin.test.assertEquals

// La etiqueta de completitud de la ficha retro, con la misma regla que la API
class FichaRetroTest {

    @Test
    fun sin_abrir_es_precintado_aunque_no_se_marque_la_caja() {
        assertEquals(Completitud.PRECINTADO, completitudDe(EstadoConservacion.SIN_ABRIR, incluyeCaja = false, incluyeManual = false))
    }

    @Test
    fun con_caja_y_manual_es_completo_solo_con_caja_es_con_caja_y_sin_caja_es_suelto() {
        assertEquals(Completitud.COMPLETO, completitudDe(EstadoConservacion.BUENO, incluyeCaja = true, incluyeManual = true))
        assertEquals(Completitud.CON_CAJA, completitudDe(EstadoConservacion.BUENO, incluyeCaja = true, incluyeManual = false))
        assertEquals(Completitud.SUELTO, completitudDe(EstadoConservacion.BUENO, incluyeCaja = false, incluyeManual = true))
    }

    @Test
    fun la_region_y_la_completitud_cuentan_como_filtros() {
        assertEquals(2, FiltrosCatalogo(region = RegionJuego.PAL, completitud = Completitud.COMPLETO).cantidad)
    }
}
