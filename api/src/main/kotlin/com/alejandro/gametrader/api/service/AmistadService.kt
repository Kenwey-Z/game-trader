package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.RelacionResponse
import com.alejandro.gametrader.api.dto.SolicitudAmistadResponse
import com.alejandro.gametrader.api.dto.VendedorResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Amistad
import com.alejandro.gametrader.api.model.EstadoAmistad
import com.alejandro.gametrader.api.model.RelacionAmistad
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.AmistadRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Sistema de amigos: enviar, aceptar y rechazar solicitudes, ver mis amigos y dejar de ser amigos
@Service
class AmistadService(
    private val amistadRepository: AmistadRepository,
    private val usuarioRepository: UsuarioRepository,
) {

    // Mis amigos por orden alfabético
    @Transactional(readOnly = true)
    fun amigos(usuarioId: Long): List<VendedorResponse> =
        amistadRepository.aceptadasDe(usuarioId)
            .map { it.otroUsuario(usuarioId).aResumen() }
            .sortedBy { it.nombre.lowercase() }

    @Transactional(readOnly = true)
    fun solicitudesRecibidas(usuarioId: Long): List<SolicitudAmistadResponse> =
        amistadRepository.pendientesRecibidas(usuarioId)
            .map { SolicitudAmistadResponse(it.id!!, it.solicitante.aResumen(), it.fecha) }

    // Qué relación tengo con otro usuario, para saber qué botón se ve en su perfil
    @Transactional(readOnly = true)
    fun relacion(usuarioId: Long, otroId: Long): RelacionResponse {
        val amistad = amistadRepository.entre(usuarioId, otroId) ?: return RelacionResponse(RelacionAmistad.NINGUNA, null)
        return when {
            amistad.estado == EstadoAmistad.ACEPTADA -> RelacionResponse(RelacionAmistad.AMIGOS, null)
            amistad.solicitante.id == usuarioId -> RelacionResponse(RelacionAmistad.SOLICITUD_ENVIADA, amistad.id)
            else -> RelacionResponse(RelacionAmistad.SOLICITUD_RECIBIDA, amistad.id)
        }
    }

    // Envía una solicitud. Si el otro ya me había enviado una, en vez de crear otra se acepta la suya
    @Transactional
    fun enviarSolicitud(usuarioId: Long, otroId: Long): RelacionResponse {
        if (usuarioId == otroId) throw ApiException.peticionIncorrecta("No puedes enviarte una solicitud a ti mismo")
        val otro = usuarioRepository.findById(otroId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
        val existente = amistadRepository.entre(usuarioId, otroId)
        return when {
            existente == null -> {
                val yo = usuarioRepository.findById(usuarioId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
                val nueva = amistadRepository.save(Amistad(solicitante = yo, destinatario = otro))
                RelacionResponse(RelacionAmistad.SOLICITUD_ENVIADA, nueva.id)
            }
            existente.estado == EstadoAmistad.ACEPTADA -> throw ApiException.conflicto("Ya sois amigos")
            existente.solicitante.id == usuarioId -> throw ApiException.conflicto("Ya le has enviado una solicitud")
            else -> {
                existente.estado = EstadoAmistad.ACEPTADA
                RelacionResponse(RelacionAmistad.AMIGOS, null)
            }
        }
    }

    // Solo quien recibe la solicitud puede aceptarla
    @Transactional
    fun aceptar(usuarioId: Long, solicitudId: Long): RelacionResponse {
        val solicitud = solicitudRecibida(usuarioId, solicitudId)
        solicitud.estado = EstadoAmistad.ACEPTADA
        return RelacionResponse(RelacionAmistad.AMIGOS, null)
    }

    // Rechazar borra la solicitud: así, más adelante, se puede volver a enviar
    @Transactional
    fun rechazar(usuarioId: Long, solicitudId: Long) {
        amistadRepository.delete(solicitudRecibida(usuarioId, solicitudId))
    }

    // Deja de ser amigo de alguien, o cancela una solicitud que le he enviado
    @Transactional
    fun eliminar(usuarioId: Long, otroId: Long) {
        val amistad = amistadRepository.entre(usuarioId, otroId)
            ?: throw ApiException.noEncontrado("No sois amigos")
        if (amistad.estado == EstadoAmistad.PENDIENTE && amistad.destinatario.id == usuarioId) {
            throw ApiException.conflicto("Esa solicitud te la han enviado a ti: acéptala o recházala")
        }
        amistadRepository.delete(amistad)
    }

    private fun solicitudRecibida(usuarioId: Long, solicitudId: Long): Amistad {
        val solicitud = amistadRepository.findById(solicitudId)
            .orElseThrow { ApiException.noEncontrado("La solicitud no existe") }
        if (solicitud.destinatario.id != usuarioId) throw ApiException.prohibido("Esa solicitud no es para ti")
        if (solicitud.estado != EstadoAmistad.PENDIENTE) throw ApiException.conflicto("Esa solicitud ya está respondida")
        return solicitud
    }
}

// Los datos públicos de un usuario que se ven en las listas: id, nombre y ciudad
fun Usuario.aResumen() = VendedorResponse(id!!, nombre, ciudad)
