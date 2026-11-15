package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.model.Aviso
import com.alejandro.gametrader.api.model.Deseo
import com.alejandro.gametrader.api.model.TipoAviso
import com.alejandro.gametrader.api.repository.AvisoRepository
import com.alejandro.gametrader.api.repository.DeseoRepository
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import kotlin.test.Test
import kotlin.test.assertEquals

// Al publicar un anuncio, avisa a quien tiene ese juego en su lista de deseos, salvo al propio vendedor
class AvisoServiceTest {

    private val avisoRepository = mock(AvisoRepository::class.java)
    private val deseoRepository = mock(DeseoRepository::class.java)
    private val servicio = AvisoService(avisoRepository, deseoRepository)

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
