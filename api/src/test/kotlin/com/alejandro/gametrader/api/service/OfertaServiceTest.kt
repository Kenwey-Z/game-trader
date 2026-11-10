package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.OfertaRequest
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.OfertaRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import java.math.BigDecimal
import java.util.Optional
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

// Reglas de las ofertas sobre anuncios
class OfertaServiceTest {

    private val ofertaRepository = mock(OfertaRepository::class.java)
    private val anuncioRepository = mock(AnuncioRepository::class.java)
    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val servicio = OfertaService(ofertaRepository, anuncioRepository, usuarioRepository)

    private val treinta = OfertaRequest(BigDecimal("30.00"))

    @BeforeTest
    fun preparar() {
        `when`(usuarioRepository.findById(MARCOS.id!!)).thenReturn(Optional.of(MARCOS))
        `when`(ofertaRepository.save(cualquiera<Oferta>())).thenAnswer { (it.arguments[0] as Oferta).apply { id = 70 } }
    }

    private fun existe(estado: EstadoAnuncio = EstadoAnuncio.DISPONIBLE) = anuncioDeLaura(estado).also {
        `when`(anuncioRepository.findById(10)).thenReturn(Optional.of(it))
    }

    @Test
    fun `no se puede ofertar en un anuncio propio`() {
        existe()
        val error = assertFailsWith<ApiException> { servicio.crear(LAURA.id!!, 10, treinta) }
        assertEquals(HttpStatus.CONFLICT, error.estado)
    }

    @Test
    fun `no se puede ofertar en un anuncio que no esta disponible`() {
        existe(EstadoAnuncio.RESERVADO)
        val error = assertFailsWith<ApiException> { servicio.crear(MARCOS.id!!, 10, treinta) }
        assertEquals(HttpStatus.CONFLICT, error.estado)
    }

    @Test
    fun `cada comprador puede tener una sola oferta pendiente por anuncio`() {
        existe()
        `when`(ofertaRepository.existsByAnuncioIdAndCompradorIdAndEstado(10, MARCOS.id!!, EstadoOferta.PENDIENTE)).thenReturn(true)
        val error = assertFailsWith<ApiException> { servicio.crear(MARCOS.id!!, 10, treinta) }
        assertEquals(HttpStatus.CONFLICT, error.estado)
    }

    @Test
    fun `una oferta pendiente no ensena los emails`() {
        existe()
        val respuesta = servicio.crear(MARCOS.id!!, 10, treinta)
        assertEquals(EstadoOferta.PENDIENTE, respuesta.estado)
        assertNull(respuesta.comprador.email)
        assertNull(respuesta.vendedor.email)
    }

    @Test
    fun `al aceptar, el anuncio se reserva, las demas pendientes se rechazan y se ven los emails`() {
        val anuncio = existe()
        val aceptada = Oferta(anuncio = anuncio, comprador = MARCOS, importe = BigDecimal("30"), id = 1)
        val otra = Oferta(anuncio = anuncio, comprador = ADMIN, importe = BigDecimal("25"), id = 2)
        `when`(ofertaRepository.findById(1)).thenReturn(Optional.of(aceptada))
        `when`(ofertaRepository.findByAnuncioIdAndEstado(10, EstadoOferta.PENDIENTE)).thenReturn(listOf(aceptada, otra))

        val respuesta = servicio.aceptar(LAURA.id!!, 1)

        assertEquals(EstadoOferta.ACEPTADA, aceptada.estado)
        assertEquals(EstadoAnuncio.RESERVADO, anuncio.estado)
        assertEquals(EstadoOferta.RECHAZADA, otra.estado)
        assertEquals("marcos@test.com", respuesta.comprador.email)
        assertEquals("laura@test.com", respuesta.vendedor.email)
    }

    @Test
    fun `solo el vendedor puede aceptar o rechazar una oferta`() {
        val oferta = Oferta(anuncio = existe(), comprador = MARCOS, importe = BigDecimal("30"), id = 1)
        `when`(ofertaRepository.findById(1)).thenReturn(Optional.of(oferta))

        assertEquals(HttpStatus.FORBIDDEN, assertFailsWith<ApiException> { servicio.aceptar(MARCOS.id!!, 1) }.estado)
        assertEquals(HttpStatus.FORBIDDEN, assertFailsWith<ApiException> { servicio.rechazar(MARCOS.id!!, 1) }.estado)
    }

    @Test
    fun `una oferta ya respondida no se puede responder otra vez`() {
        val oferta = Oferta(anuncio = existe(), comprador = MARCOS, importe = BigDecimal("30"), estado = EstadoOferta.RECHAZADA, id = 1)
        `when`(ofertaRepository.findById(1)).thenReturn(Optional.of(oferta))

        assertEquals(HttpStatus.CONFLICT, assertFailsWith<ApiException> { servicio.aceptar(LAURA.id!!, 1) }.estado)
    }
}
