package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Amistad
import com.alejandro.gametrader.api.model.EstadoAmistad
import com.alejandro.gametrader.api.model.RelacionAmistad
import com.alejandro.gametrader.api.repository.AmistadRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import java.util.Optional
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Reglas de los amigos: nadie se envía solicitudes a sí mismo, no se duplican, una solicitud cruzada
// se acepta sola y solo quien la recibe puede responderla
class AmistadServiceTest {

    private val amistadRepository = mock(AmistadRepository::class.java)
    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val servicio = AmistadService(amistadRepository, usuarioRepository)

    private fun existen() {
        `when`(usuarioRepository.findById(LAURA.id!!)).thenReturn(Optional.of(LAURA))
        `when`(usuarioRepository.findById(MARCOS.id!!)).thenReturn(Optional.of(MARCOS))
    }

    @Test
    fun `no puedes enviarte una solicitud a ti mismo`() {
        val error = assertFailsWith<ApiException> { servicio.enviarSolicitud(LAURA.id!!, LAURA.id!!) }

        assertEquals(HttpStatus.BAD_REQUEST, error.estado)
    }

    @Test
    fun `una solicitud nueva queda pendiente`() {
        existen()
        `when`(amistadRepository.save(cualquiera<Amistad>())).thenAnswer { it.arguments[0] }

        val resultado = servicio.enviarSolicitud(LAURA.id!!, MARCOS.id!!)

        assertEquals(RelacionAmistad.SOLICITUD_ENVIADA, resultado.relacion)
    }

    @Test
    fun `no se puede enviar dos veces la misma solicitud`() {
        existen()
        `when`(amistadRepository.entre(LAURA.id!!, MARCOS.id!!)).thenReturn(Amistad(LAURA, MARCOS, id = 1))

        val error = assertFailsWith<ApiException> { servicio.enviarSolicitud(LAURA.id!!, MARCOS.id!!) }

        assertEquals(HttpStatus.CONFLICT, error.estado)
    }

    @Test
    fun `si el otro ya te habia enviado una solicitud, se aceptan las dos`() {
        existen()
        val suya = Amistad(solicitante = MARCOS, destinatario = LAURA, id = 1)
        `when`(amistadRepository.entre(LAURA.id!!, MARCOS.id!!)).thenReturn(suya)

        val resultado = servicio.enviarSolicitud(LAURA.id!!, MARCOS.id!!)

        assertEquals(RelacionAmistad.AMIGOS, resultado.relacion)
        assertEquals(EstadoAmistad.ACEPTADA, suya.estado)
        verify(amistadRepository, never()).save(cualquiera<Amistad>())
    }

    @Test
    fun `solo quien recibe la solicitud puede aceptarla`() {
        val solicitud = Amistad(solicitante = LAURA, destinatario = MARCOS, id = 1)
        `when`(amistadRepository.findById(1)).thenReturn(Optional.of(solicitud))

        val error = assertFailsWith<ApiException> { servicio.aceptar(LAURA.id!!, 1) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
        assertEquals(EstadoAmistad.PENDIENTE, solicitud.estado)
    }

    @Test
    fun `quien recibe la solicitud la acepta y pasan a ser amigos`() {
        val solicitud = Amistad(solicitante = LAURA, destinatario = MARCOS, id = 1)
        `when`(amistadRepository.findById(1)).thenReturn(Optional.of(solicitud))

        servicio.aceptar(MARCOS.id!!, 1)

        assertEquals(EstadoAmistad.ACEPTADA, solicitud.estado)
    }
}
