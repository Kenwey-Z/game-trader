package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.ConversacionResponse
import com.alejandro.gametrader.api.dto.MensajeResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Conversacion
import com.alejandro.gametrader.api.model.Mensaje
import com.alejandro.gametrader.api.repository.ConversacionRepository
import com.alejandro.gametrader.api.repository.MensajeRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

// Chat entre usuarios: cada pareja tiene una conversación, y solo sus dos participantes la ven
@Service
class ChatService(
    private val conversacionRepository: ConversacionRepository,
    private val mensajeRepository: MensajeRepository,
    private val usuarioRepository: UsuarioRepository,
) {

    @Transactional(readOnly = true)
    fun conversaciones(usuarioId: Long): List<ConversacionResponse> =
        conversacionRepository.delUsuario(usuarioId).map { it.aRespuesta(usuarioId) }

    // Abre la conversación con otro usuario: si ya existe se devuelve, y si no, se crea vacía
    @Transactional
    fun abrir(usuarioId: Long, otroId: Long): ConversacionResponse {
        if (usuarioId == otroId) throw ApiException.peticionIncorrecta("No puedes escribirte a ti mismo")
        val otro = usuarioRepository.findById(otroId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
        if (otro.bloqueado) throw ApiException.conflicto("Este usuario está bloqueado y no puede recibir mensajes")
        // El de id menor siempre es usuario1: así cada pareja tiene una única conversación
        val (menor, mayor) = if (usuarioId < otroId) usuarioId to otroId else otroId to usuarioId
        val conversacion = conversacionRepository.findByUsuario1IdAndUsuario2Id(menor, mayor)
            ?: conversacionRepository.save(
                Conversacion(
                    usuario1 = usuarioRepository.getReferenceById(menor),
                    usuario2 = usuarioRepository.getReferenceById(mayor),
                )
            )
        return conversacion.aRespuesta(usuarioId)
    }

    // Mensajes posteriores a desdeId (0 = todos). Al leerlos, los del otro usuario quedan como leídos
    @Transactional
    fun mensajes(usuarioId: Long, conversacionId: Long, desdeId: Long): List<MensajeResponse> {
        conversacionPropia(usuarioId, conversacionId)
        mensajeRepository.marcarLeidos(conversacionId, usuarioId)
        return mensajeRepository.findByConversacionIdAndIdGreaterThanOrderByIdAsc(conversacionId, desdeId)
            .map { it.aRespuesta() }
    }

    @Transactional
    fun enviar(usuarioId: Long, conversacionId: Long, texto: String): MensajeResponse {
        val conversacion = conversacionPropia(usuarioId, conversacionId)
        // Sin fracciones de segundo, igual que la guarda MySQL
        val ahora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
        val mensaje = mensajeRepository.save(
            Mensaje(
                conversacion = conversacion,
                autor = usuarioRepository.getReferenceById(usuarioId),
                texto = texto.trim(),
                fecha = ahora,
            )
        )
        conversacion.fechaUltimoMensaje = ahora
        return mensaje.aRespuesta()
    }

    // Solo los dos participantes pueden leer o escribir en una conversación
    private fun conversacionPropia(usuarioId: Long, conversacionId: Long): Conversacion {
        val conversacion = conversacionRepository.findById(conversacionId)
            .orElseThrow { ApiException.noEncontrado("La conversación no existe") }
        if (!conversacion.participa(usuarioId)) throw ApiException.prohibido("No participas en esta conversación")
        return conversacion
    }

    private fun Conversacion.aRespuesta(usuarioId: Long) = ConversacionResponse(
        id = id!!,
        otroUsuario = otroUsuario(usuarioId).aResumen(),
        ultimoMensaje = mensajeRepository.findFirstByConversacionIdOrderByIdDesc(id!!)?.texto,
        fechaUltimoMensaje = fechaUltimoMensaje,
        noLeidos = mensajeRepository.countByConversacionIdAndAutorIdNotAndLeidoFalse(id!!, usuarioId),
    )

    private fun Mensaje.aRespuesta() = MensajeResponse(id!!, autor.id!!, texto, fecha, leido)
}
