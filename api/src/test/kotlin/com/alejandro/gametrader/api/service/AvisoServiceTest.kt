package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.model.Aviso
import com.alejandro.gametrader.api.model.Deseo
import com.alejandro.gametrader.api.model.Favorito
import com.alejandro.gametrader.api.model.TipoAviso
import com.alejandro.gametrader.api.repository.AvisoRepository
import com.alejandro.gametrader.api.repository.DeseoRepository
import com.alejandro.gametrader.api.repository.FavoritoRepository
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals

// Al publicar un anuncio, avisa a quien tiene ese juego en su lista de deseos, y al cambiar su precio, a quien lo tiene
// en favoritos. Nunca al propio vendedor
class AvisoServiceTest {

    private val avisoRepository = mock(AvisoRepository::class.java)
    private val deseoRepository = mock(DeseoRepository::class.java)
    private val favoritoRepository = mock(FavoritoRepository::class.java)
    private val servicio = AvisoService(avisoRepository, deseoRepository, favoritoRepository)

    @Test
    fun `al cambiar el precio avisa a quien lo tiene en favoritos, con los dos precios, pero no al vendedor`() {
        val anuncio = anuncioDeLaura()
        `when`(favoritoRepository.findDeQuienGuardo(anuncio.id!!)).thenReturn(
            listOf(
                Favorito(usuario = MARCOS, anuncio = anuncio, precioGuardado = BigDecimal("50.00"), id = 1),
                Favorito(usuario = LAURA, anuncio = anuncio, precioGuardado = BigDecimal("50.00"), id = 2),
            ),
        )

        servicio.avisarCambioPrecio(anuncio, BigDecimal("50.00"))

        val guardado = ArgumentCaptor.forClass(Aviso::class.java)
        verify(avisoRepository, times(1)).save(guardado.capture())
        assertEquals(MARCOS, guardado.value.usuario)
        assertEquals(TipoAviso.PRECIO_FAVORITO, guardado.value.tipo)
        assertEquals("50.00;40.00", guardado.value.detalle)
        assertEquals(anuncio, guardado.value.anuncio)
    }

    @Test
    fun `avisa a quien desea el juego, con el precio, pero no al vendedor`() {
        val anuncio = anuncioDeLaura()
        `when`(deseoRepository.findDeQuienDesea(anuncio.producto.id!!)).thenReturn(
            listOf(Deseo(usuario = MARCOS, producto = anuncio.producto, id = 1), Deseo(usuario = LAURA, producto = anuncio.producto, id = 2)),
        )

        servicio.avisarDeseos(anuncio)

        val guardado = ArgumentCaptor.forClass(Aviso::class.java)
        verify(avisoRepository, times(1)).save(guardado.capture())
        assertEquals(MARCOS, guardado.value.usuario)
        assertEquals(TipoAviso.DESEO_EN_VENTA, guardado.value.tipo)
        assertEquals("40.00", guardado.value.detalle)
        assertEquals(anuncio, guardado.value.anuncio)
    }
}
