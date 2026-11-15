package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Conversacion
import com.alejandro.gametrader.api.model.Mensaje
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.model.TipoMensaje
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.ConversacionRepository
import com.alejandro.gametrader.api.repository.MensajeRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.Optional
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// Permisos del chat: solo los dos participantes leen y escriben, y cada pareja tiene una sola conversación
class ChatServiceTest {

    private val conversacionRepository = mock(ConversacionRepository::class.java)
    private val mensajeRepository = mock(MensajeRepository::class.java)
    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val servicio = ChatService(conversacionRepository, mensajeRepository, usuarioRepository)

    private val sara = Usuario(nombre = "Sara", nombreUsuario = "sara", email = "sara@test.com", contrasenaHash = "x", id = 4)
    private val conversacion = Conversacion(usuario1 = LAURA, usuario2 = MARCOS, id = 1)

    @Test
    fun `quien no participa no puede leer la conversacion`() {
        `when`(conversacionRepository.findById(1)).thenReturn(Optional.of(conversacion))

        val error = assertFailsWith<ApiException> { servicio.mensajes(sara.id!!, 1, 0) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
    }

    @Test
    fun `quien no participa no puede escribir en la conversacion`() {
        `when`(conversacionRepository.findById(1)).thenReturn(Optional.of(conversacion))

        val error = assertFailsWith<ApiException> { servicio.enviar(sara.id!!, 1, "Hola") }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
        verify(mensajeRepository, never()).save(cualquiera<Mensaje>())
    }

    @Test
    fun `no puedes escribirte a ti mismo`() {
        val error = assertFailsWith<ApiException> { servicio.abrir(LAURA.id!!, LAURA.id!!) }

        assertEquals(HttpStatus.BAD_REQUEST, error.estado)
    }

    @Test
    fun `si la conversacion ya existe se reutiliza, la abra quien la abra`() {
        `when`(usuarioRepository.findById(LAURA.id!!)).thenReturn(Optional.of(LAURA))
        `when`(conversacionRepository.findByUsuario1IdAndUsuario2Id(LAURA.id!!, MARCOS.id!!)).thenReturn(conversacion)

        // Marcos (id 3) abre la conversación con Laura (id 2): se busca como (2, 3)
        val resultado = servicio.abrir(MARCOS.id!!, LAURA.id!!)

        assertEquals(1, resultado.id)
        assertEquals(LAURA.id, resultado.otroUsuario.id)
        verify(conversacionRepository, never()).save(cualquiera<Conversacion>())
    }

    @Test
    fun `al enviar un mensaje se actualiza la fecha de la conversacion`() {
        `when`(conversacionRepository.findById(1)).thenReturn(Optional.of(conversacion))
        `when`(usuarioRepository.getReferenceById(MARCOS.id!!)).thenReturn(MARCOS)
        `when`(mensajeRepository.save(cualquiera<Mensaje>())).thenAnswer { (it.arguments[0] as Mensaje).apply { id = 9 } }
        conversacion.fechaUltimoMensaje = LocalDateTime.of(2026, 1, 1, 10, 0)

        val mensaje = servicio.enviar(MARCOS.id!!, 1, "  ¿Sigue disponible?  ")

        assertEquals("¿Sigue disponible?", mensaje.texto)
        assertEquals(mensaje.fecha, conversacion.fechaUltimoMensaje)
        assertTrue(conversacion.fechaUltimoMensaje.isAfter(LocalDateTime.of(2026, 1, 1, 10, 0)))
    }

    private fun guardarMensajes() {
        `when`(mensajeRepository.save(cualquiera<Mensaje>())).thenAnswer { it.arguments[0] }
    }

    @Test
    fun `una oferta llega al chat de comprador y vendedor, escrita por el comprador`() {
        guardarMensajes()
        `when`(conversacionRepository.findByUsuario1IdAndUsuario2Id(LAURA.id!!, MARCOS.id!!)).thenReturn(conversacion)
        val oferta = Oferta(anuncio = anuncioDeLaura(), comprador = MARCOS, importe = BigDecimal("30.00"), id = 7)

        servicio.avisarOferta(oferta, TipoMensaje.OFERTA, MARCOS)

        val guardado = ArgumentCaptor.forClass(Mensaje::class.java)
        verify(mensajeRepository).save(guardado.capture())
        assertEquals(MARCOS, guardado.value.autor)
        assertEquals(TipoMensaje.OFERTA, guardado.value.tipo)
        assertEquals(oferta, guardado.value.oferta)
        assertEquals("30.00", guardado.value.texto)
    }

    @Test
    fun `la respuesta a una oferta la escribe el vendedor y crea la conversacion si no existia`() {
        guardarMensajes()
        `when`(usuarioRepository.getReferenceById(LAURA.id!!)).thenReturn(LAURA)
        `when`(usuarioRepository.getReferenceById(MARCOS.id!!)).thenReturn(MARCOS)
        `when`(conversacionRepository.save(cualquiera<Conversacion>())).thenAnswer { it.arguments[0] }
        val oferta = Oferta(anuncio = anuncioDeLaura(), comprador = MARCOS, importe = BigDecimal("30.00"), id = 7)

        servicio.avisarOferta(oferta, TipoMensaje.OFERTA_ACEPTADA, LAURA)

        val guardado = ArgumentCaptor.forClass(Mensaje::class.java)
        verify(mensajeRepository).save(guardado.capture())
        assertEquals(LAURA, guardado.value.autor)
        assertEquals(LAURA, guardado.value.conversacion.usuario1)
        assertEquals(MARCOS, guardado.value.conversacion.usuario2)
    }
}
