package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.model.Aviso
import com.alejandro.gametrader.api.model.Completitud
import com.alejandro.gametrader.api.model.Deseo
import com.alejandro.gametrader.api.model.ElementoBiblioteca
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.Favorito
import com.alejandro.gametrader.api.model.RegionJuego
import com.alejandro.gametrader.api.model.TipoAviso
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.AvisoRepository
import com.alejandro.gametrader.api.repository.DeseoRepository
import com.alejandro.gametrader.api.repository.FavoritoRepository
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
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

    @Test
    fun `no avisa de un anuncio que no cumple las condiciones del deseo`() {
        val anuncio = anuncioDeLaura()
        `when`(deseoRepository.findDeQuienDesea(anuncio.producto.id!!)).thenReturn(
            listOf(
                Deseo(usuario = MARCOS, producto = anuncio.producto, precioMaximo = BigDecimal("30.00"), id = 1),
                Deseo(usuario = ADMIN, producto = anuncio.producto, completitudMinima = Completitud.COMPLETO, id = 2),
            ),
        )

        servicio.avisarDeseos(anuncio)

        verify(avisoRepository, never()).save(cualquiera())
    }

    @Test
    fun `avisa de un objeto de biblioteca que cumple el deseo, con el id y el nombre del dueño`() {
        val objeto = objetoDeLaura(region = RegionJuego.PAL_ESP)
        `when`(deseoRepository.findDeQuienDesea(objeto.producto.id!!)).thenReturn(
            listOf(
                Deseo(usuario = MARCOS, producto = objeto.producto, region = RegionJuego.PAL, precioMaximo = BigDecimal("5.00"), id = 1),
                Deseo(usuario = ADMIN, producto = objeto.producto, region = RegionJuego.NTSC_J, id = 2),
                Deseo(usuario = LAURA, producto = objeto.producto, id = 3),
            ),
        )

        servicio.avisarDeseosEnBiblioteca(objeto)

        val guardado = ArgumentCaptor.forClass(Aviso::class.java)
        verify(avisoRepository, times(1)).save(guardado.capture())
        assertEquals(MARCOS, guardado.value.usuario)
        assertEquals(TipoAviso.DESEO_EN_BIBLIOTECA, guardado.value.tipo)
        assertEquals("2;Laura", guardado.value.detalle)
    }

    @Test
    fun `no avisa de un objeto de biblioteca si su dueño no acepta ofertas`() {
        val dueno = Usuario(nombre = "Laura", nombreUsuario = "laura2", email = "l2@test.com", contrasenaHash = "x", aceptaOfertasBiblioteca = false, id = 7)
        val objeto = objetoDeLaura().also { it.usuario = dueno }

        servicio.avisarDeseosEnBiblioteca(objeto)

        verify(deseoRepository, never()).findDeQuienDesea(objeto.producto.id!!)
        verify(avisoRepository, never()).save(cualquiera())
    }

    private fun objetoDeLaura(region: RegionJuego? = null) = ElementoBiblioteca(
        usuario = LAURA,
        producto = anuncioDeLaura().producto,
        conservacion = EstadoConservacion.BUENO,
        incluyeCaja = true,
        incluyeManual = true,
        region = region,
        id = 30,
    )
}
