package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.CaratulaPropuesta
import com.alejandro.gametrader.api.model.EstadoPropuesta
import com.alejandro.gametrader.api.model.JuegoCatalogo
import com.alejandro.gametrader.api.model.RegionJuego
import com.alejandro.gametrader.api.repository.CaratulaPropuestaRepository
import com.alejandro.gametrader.api.repository.JuegoCatalogoRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockMultipartFile
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.util.Optional
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Portadas que suben los usuarios: solo para juegos sin carátula, una pendiente por usuario y juego, un límite al día,
// solo fotos de verdad, y siempre quedan pendientes y reducidas a 300 px
class PortadaServiceTest {

    private val propuestaRepository = mock(CaratulaPropuestaRepository::class.java)
    private val juegoRepository = mock(JuegoCatalogoRepository::class.java)
    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val servicio = PortadaService(propuestaRepository, juegoRepository, usuarioRepository)

    private fun juego(tieneCaratula: Boolean = false) = JuegoCatalogo(
        plataforma = NES, titulo = "Kirby's Adventure", region = RegionJuego.PAL, nombreOriginal = "Kirby's Adventure (Europe)",
        tieneCaratula = tieneCaratula, id = 50,
    )

    private fun foto(ancho: Int = 600, alto: Int = 800): MockMultipartFile {
        val salida = ByteArrayOutputStream()
        ImageIO.write(BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB), "png", salida)
        return MockMultipartFile("archivo", "portada.png", "image/png", salida.toByteArray())
    }

    @Test
    fun `la portada queda pendiente y reducida a 300 px`() {
        `when`(juegoRepository.findById(50)).thenReturn(Optional.of(juego()))
        `when`(usuarioRepository.getReferenceById(MARCOS.id!!)).thenReturn(MARCOS)

        servicio.proponer(MARCOS.id!!, 50, foto())

        val guardada = ArgumentCaptor.forClass(CaratulaPropuesta::class.java)
        verify(propuestaRepository).save(guardada.capture())
        assertEquals(EstadoPropuesta.PENDIENTE, guardada.value.estado)
        assertEquals(MARCOS, guardada.value.usuario)
        assertEquals(300, ImageIO.read(guardada.value.imagen.inputStream()).width)
    }

    @Test
    fun `no se puede mandar portada a un juego que ya tiene`() {
        `when`(juegoRepository.findById(50)).thenReturn(Optional.of(juego(tieneCaratula = true)))

        assertEquals(HttpStatus.CONFLICT, assertFailsWith<ApiException> { servicio.proponer(MARCOS.id!!, 50, foto()) }.estado)
        verify(propuestaRepository, never()).save(cualquiera())
    }

    @Test
    fun `una portada pendiente por usuario y juego`() {
        `when`(juegoRepository.findById(50)).thenReturn(Optional.of(juego()))
        `when`(propuestaRepository.existsByUsuarioIdAndJuegoIdAndEstado(MARCOS.id!!, 50, EstadoPropuesta.PENDIENTE)).thenReturn(true)

        val error = assertFailsWith<ApiException> { servicio.proponer(MARCOS.id!!, 50, foto()) }

        assertEquals(HttpStatus.CONFLICT, error.estado)
        assertEquals("pendiente", error.errores["portada"])
    }

    @Test
    fun `como mucho cinco portadas al dia`() {
        `when`(juegoRepository.findById(50)).thenReturn(Optional.of(juego()))
        `when`(propuestaRepository.countByUsuarioIdAndFechaAfter(igual(MARCOS.id!!), cualquiera())).thenReturn(5)

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, assertFailsWith<ApiException> { servicio.proponer(MARCOS.id!!, 50, foto()) }.estado)
    }

    @Test
    fun `un archivo que no es una foto se rechaza`() {
        `when`(juegoRepository.findById(50)).thenReturn(Optional.of(juego()))
        val texto = MockMultipartFile("archivo", "portada.png", "image/png", "no soy una foto".toByteArray())

        assertEquals(HttpStatus.BAD_REQUEST, assertFailsWith<ApiException> { servicio.proponer(MARCOS.id!!, 50, texto) }.estado)
    }
}
