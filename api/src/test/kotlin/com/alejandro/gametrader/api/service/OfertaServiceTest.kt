package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.OfertaRequest
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.ElementoBiblioteca
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.model.OrigenOferta
import com.alejandro.gametrader.api.model.TipoAviso
import com.alejandro.gametrader.api.model.TipoMensaje
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.ElementoBibliotecaRepository
import com.alejandro.gametrader.api.repository.OfertaRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import java.math.BigDecimal
import java.util.Optional
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

// Reglas de las ofertas sobre anuncios y sobre objetos de bibliotecas
class OfertaServiceTest {

    private val ofertaRepository = mock(OfertaRepository::class.java)
    private val anuncioRepository = mock(AnuncioRepository::class.java)
    private val elementoRepository = mock(ElementoBibliotecaRepository::class.java)
    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val chatService = mock(ChatService::class.java)
    private val avisoService = mock(AvisoService::class.java)
    private val servicio = OfertaService(ofertaRepository, anuncioRepository, elementoRepository, usuarioRepository, chatService, avisoService)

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
        `when`(ofertaRepository.existsByAnuncioIdAndCompradorIdAndEstadoIn(10, MARCOS.id!!, listOf(EstadoOferta.PENDIENTE, EstadoOferta.CONTRAOFERTA))).thenReturn(true)
        val error = assertFailsWith<ApiException> { servicio.crear(MARCOS.id!!, 10, treinta) }
        assertEquals(HttpStatus.CONFLICT, error.estado)
    }

    @Test
    fun `al hacer una oferta le llega al vendedor por el chat`() {
        existe()
        val respuesta = servicio.crear(MARCOS.id!!, 10, treinta)
        assertEquals(EstadoOferta.PENDIENTE, respuesta.estado)
        verify(chatService).avisarOferta(cualquiera(), igual(TipoMensaje.OFERTA), igual(MARCOS))
    }

    @Test
    fun `al aceptar, el anuncio se reserva, las demas pendientes se rechazan y todo se avisa por el chat`() {
        val anuncio = existe()
        val aceptada = Oferta(anuncio = anuncio, comprador = MARCOS, importe = BigDecimal("30"), id = 1)
        val otra = Oferta(anuncio = anuncio, comprador = ADMIN, importe = BigDecimal("25"), id = 2)
        `when`(ofertaRepository.findById(1)).thenReturn(Optional.of(aceptada))
        `when`(ofertaRepository.findByAnuncioIdAndEstadoIn(10, listOf(EstadoOferta.PENDIENTE, EstadoOferta.CONTRAOFERTA))).thenReturn(listOf(aceptada, otra))

        val respuesta = servicio.aceptar(LAURA.id!!, 1)

        assertEquals(EstadoOferta.ACEPTADA, aceptada.estado)
        assertEquals(EstadoAnuncio.RESERVADO, anuncio.estado)
        assertEquals(EstadoOferta.RECHAZADA, otra.estado)
        assertEquals(EstadoOferta.ACEPTADA, respuesta.estado)
        verify(chatService).avisarOferta(aceptada, TipoMensaje.OFERTA_ACEPTADA, LAURA)
        verify(chatService).avisarOferta(otra, TipoMensaje.OFERTA_RECHAZADA, LAURA)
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

    // ---------- Ofertas sobre la biblioteca ----------

    private fun objetoDe(dueno: com.alejandro.gametrader.api.model.Usuario) = ElementoBiblioteca(
        usuario = dueno,
        producto = anuncioDeLaura().producto,
        conservacion = EstadoConservacion.BUENO,
        id = 30,
    ).also { `when`(elementoRepository.findById(30)).thenReturn(Optional.of(it)) }

    @Test
    fun `se puede ofertar sobre un objeto de la biblioteca de otro`() {
        objetoDe(LAURA)
        val respuesta = servicio.crearEnBiblioteca(MARCOS.id!!, 30, treinta)
        assertEquals(OrigenOferta.BIBLIOTECA, respuesta.origen)
        assertEquals(30L, respuesta.elementoBibliotecaId)
        assertNull(respuesta.anuncioId)
    }

    @Test
    fun `si el dueño ha desactivado las ofertas de biblioteca se rechaza con 409 y su mensaje`() {
        val dueno = Usuario(nombre = "Sara", nombreUsuario = "sara", email = "sara@test.com", contrasenaHash = "x", aceptaOfertasBiblioteca = false, id = 4)
        objetoDe(dueno)
        val error = assertFailsWith<ApiException> { servicio.crearEnBiblioteca(MARCOS.id!!, 30, treinta) }
        assertEquals(HttpStatus.CONFLICT, error.estado)
        assertEquals("Este usuario no acepta ofertas sobre su biblioteca", error.message)
    }

    @Test
    fun `no se puede ofertar sobre la biblioteca propia`() {
        objetoDe(MARCOS)
        assertEquals(HttpStatus.CONFLICT, assertFailsWith<ApiException> { servicio.crearEnBiblioteca(MARCOS.id!!, 30, treinta) }.estado)
    }

    @Test
    fun `aceptar una oferta de biblioteca no cambia nada mas`() {
        val dueno = Usuario(nombre = "Laura", nombreUsuario = "laura", email = "laura@test.com", contrasenaHash = "x", id = 2)
        val elemento = objetoDe(dueno)
        val oferta = Oferta(elementoBiblioteca = elemento, comprador = MARCOS, importe = BigDecimal("30"), id = 5)
        `when`(ofertaRepository.findById(5)).thenReturn(Optional.of(oferta))

        val respuesta = servicio.aceptar(dueno.id!!, 5)

        assertEquals(EstadoOferta.ACEPTADA, respuesta.estado)
        org.mockito.Mockito.verify(ofertaRepository, org.mockito.Mockito.never()).findByAnuncioIdAndEstadoIn(org.mockito.ArgumentMatchers.anyLong(), cualquiera())
    }

    @Test
    fun `con las ofertas desactivadas, las pendientes se pueden seguir respondiendo`() {
        val dueno = Usuario(nombre = "Sara", nombreUsuario = "sara", email = "sara@test.com", contrasenaHash = "x", aceptaOfertasBiblioteca = false, id = 4)
        val oferta = Oferta(elementoBiblioteca = objetoDe(dueno), comprador = MARCOS, importe = BigDecimal("30"), id = 6)
        `when`(ofertaRepository.findById(6)).thenReturn(Optional.of(oferta))

        assertEquals(EstadoOferta.RECHAZADA, servicio.rechazar(dueno.id!!, 6).estado)
    }

    // ---------- Contraofertas ----------

    private fun pendienteDeMarcos(importe: String = "30") =
        Oferta(anuncio = existe(), comprador = MARCOS, importe = BigDecimal(importe), id = 1).also {
            `when`(ofertaRepository.findById(1)).thenReturn(Optional.of(it))
        }

    @Test
    fun `el vendedor puede contraofertar y le toca responder al comprador`() {
        val oferta = pendienteDeMarcos()

        val respuesta = servicio.contraofertar(LAURA.id!!, 1, OfertaRequest(BigDecimal("36.00")))

        assertEquals(EstadoOferta.CONTRAOFERTA, respuesta.estado)
        assertEquals(BigDecimal("36.00"), respuesta.contraoferta)
        verify(chatService).avisarOferta(oferta, TipoMensaje.CONTRAOFERTA, LAURA)
        // Ahora el vendedor ya no puede aceptarla: es el turno del comprador
        assertEquals(HttpStatus.FORBIDDEN, assertFailsWith<ApiException> { servicio.aceptar(LAURA.id!!, 1) }.estado)
    }

    @Test
    fun `solo el vendedor puede contraofertar, y con un precio distinto`() {
        pendienteDeMarcos()

        assertEquals(HttpStatus.FORBIDDEN, assertFailsWith<ApiException> { servicio.contraofertar(MARCOS.id!!, 1, OfertaRequest(BigDecimal("36"))) }.estado)
        assertEquals(HttpStatus.BAD_REQUEST, assertFailsWith<ApiException> { servicio.contraofertar(LAURA.id!!, 1, OfertaRequest(BigDecimal("30.00"))) }.estado)
    }

    @Test
    fun `si el comprador acepta la contraoferta, el anuncio se reserva y el aviso lo escribe el comprador`() {
        val oferta = pendienteDeMarcos()
        servicio.contraofertar(LAURA.id!!, 1, OfertaRequest(BigDecimal("36.00")))
        `when`(ofertaRepository.findByAnuncioIdAndEstadoIn(10, listOf(EstadoOferta.PENDIENTE, EstadoOferta.CONTRAOFERTA))).thenReturn(listOf(oferta))

        val respuesta = servicio.aceptar(MARCOS.id!!, 1)

        assertEquals(EstadoOferta.ACEPTADA, respuesta.estado)
        assertEquals(EstadoAnuncio.RESERVADO, oferta.anuncio!!.estado)
        verify(chatService).avisarOferta(oferta, TipoMensaje.OFERTA_ACEPTADA, MARCOS)
    }

    @Test
    fun `el comprador puede rechazar la contraoferta`() {
        val oferta = pendienteDeMarcos()
        servicio.contraofertar(LAURA.id!!, 1, OfertaRequest(BigDecimal("36.00")))

        assertEquals(EstadoOferta.RECHAZADA, servicio.rechazar(MARCOS.id!!, 1).estado)
        verify(chatService).avisarOferta(oferta, TipoMensaje.OFERTA_RECHAZADA, MARCOS)
    }

    // ---------- Cancelar reservas ----------

    private fun aceptadaDeMarcos() = Oferta(
        anuncio = existe(EstadoAnuncio.RESERVADO), comprador = MARCOS, importe = BigDecimal("30"), estado = EstadoOferta.ACEPTADA, id = 1,
    ).also { `when`(ofertaRepository.findById(1)).thenReturn(Optional.of(it)) }

    @Test
    fun `el comprador cancela la reserva, el anuncio vuelve a disponible y a la vendedora le llega el aviso`() {
        val oferta = aceptadaDeMarcos()

        val respuesta = servicio.cancelar(MARCOS.id!!, 1, "  Me ha surgido un imprevisto ")

        assertEquals(EstadoOferta.CANCELADA, respuesta.estado)
        assertEquals("Me ha surgido un imprevisto", respuesta.motivoCancelacion)
        assertEquals(EstadoAnuncio.DISPONIBLE, oferta.anuncio!!.estado)
        verify(chatService).avisarOferta(oferta, TipoMensaje.OFERTA_CANCELADA, MARCOS)
        verify(avisoService).avisar(igual(LAURA), igual(TipoAviso.RESERVA_CANCELADA), igual(oferta.anuncio!!.producto.titulo), igual("Me ha surgido un imprevisto"), igual(oferta.anuncio))
    }

    @Test
    fun `solo el comprador o el vendedor pueden cancelar, y solo una oferta aceptada`() {
        aceptadaDeMarcos()
        assertEquals(HttpStatus.FORBIDDEN, assertFailsWith<ApiException> { servicio.cancelar(ADMIN.id!!, 1, null) }.estado)

        pendienteDeMarcos()
        assertEquals(HttpStatus.CONFLICT, assertFailsWith<ApiException> { servicio.cancelar(MARCOS.id!!, 1, null) }.estado)
    }
}
