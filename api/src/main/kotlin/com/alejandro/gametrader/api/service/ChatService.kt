package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.aResumen
import com.alejandro.gametrader.api.dto.ConversacionResponse
import com.alejandro.gametrader.api.dto.MensajeResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Conversacion
import com.alejandro.gametrader.api.model.Mensaje
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.model.TipoMensaje
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.model.importeActual
import com.alejandro.gametrader.api.model.vendedor
import com.alejandro.gametrader.api.repository.ConversacionRepository
import com.alejandro.gametrader.api.repository.MensajeRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

// Chat entre usuarios: cada pareja tiene una conversación, y solo sus dos participantes la ven.
// Las ofertas también pasan por aquí, como avisos dentro de la conversación entre comprador y vendedor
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
        if (otro.estaBloqueado()) throw ApiException.conflicto("Este usuario está bloqueado y no puede recibir mensajes")
        return conversacionEntre(usuarioId, otroId).aRespuesta(usuarioId)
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
        return guardar(conversacion, usuarioRepository.getReferenceById(usuarioId), texto.trim()).aRespuesta()
    }

    // Deja en el chat entre comprador y vendedor el aviso de un paso de la oferta, escrito por quien lo da: el
    // comprador la hace, el vendedor contraoferta, y quien tenga que responder la acepta o la rechaza. En el texto
    // va el importe de ese paso. Se llama desde OfertaService, dentro de su misma transacción
    fun avisarOferta(oferta: Oferta, tipo: TipoMensaje, autor: Usuario) {
        val importe = if (tipo == TipoMensaje.OFERTA) oferta.importe else oferta.importeActual
        val conversacion = conversacionEntre(oferta.comprador.id!!, oferta.vendedor.id!!)
        guardar(conversacion, autor, importe.toPlainString(), tipo, oferta)
    }

    // La conversación de la pareja, o una nueva si todavía no habían hablado. El de id menor siempre es
    // usuario1: así cada pareja tiene una única conversación
    private fun conversacionEntre(unoId: Long, otroId: Long): Conversacion {
        val (menor, mayor) = if (unoId < otroId) unoId to otroId else otroId to unoId
        return conversacionRepository.findByUsuario1IdAndUsuario2Id(menor, mayor)
            ?: conversacionRepository.save(
                Conversacion(
                    usuario1 = usuarioRepository.getReferenceById(menor),
                    usuario2 = usuarioRepository.getReferenceById(mayor),
                )
            )
    }

    // Guarda el mensaje y sube la conversación al principio de la lista
    private fun guardar(
        conversacion: Conversacion,
        autor: Usuario,
        texto: String,
        tipo: TipoMensaje = TipoMensaje.TEXTO,
        oferta: Oferta? = null,
    ): Mensaje {
        // Sin fracciones de segundo, igual que la guarda MySQL
        val ahora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
        val mensaje = mensajeRepository.save(
            Mensaje(conversacion = conversacion, autor = autor, tipo = tipo, oferta = oferta, texto = texto, fecha = ahora)
        )
        conversacion.fechaUltimoMensaje = ahora
        return mensaje
    }

    // Solo los dos participantes pueden leer o escribir en una conversación
    private fun conversacionPropia(usuarioId: Long, conversacionId: Long): Conversacion {
        val conversacion = conversacionRepository.findById(conversacionId)
            .orElseThrow { ApiException.noEncontrado("La conversación no existe") }
        if (!conversacion.participa(usuarioId)) throw ApiException.prohibido("No participas en esta conversación")
        return conversacion
    }

    private fun Conversacion.aRespuesta(usuarioId: Long): ConversacionResponse {
        val ultimo = mensajeRepository.findFirstByConversacionIdOrderByIdDesc(id!!)
        return ConversacionResponse(
            id = id!!,
            otroUsuario = otroUsuario(usuarioId).aResumen(),
            ultimoMensaje = ultimo?.texto,
            tipoUltimoMensaje = ultimo?.tipo,
            fechaUltimoMensaje = fechaUltimoMensaje,
            noLeidos = mensajeRepository.countByConversacionIdAndAutorIdNotAndLeidoFalse(id!!, usuarioId),
        )
    }

    private fun Mensaje.aRespuesta() = MensajeResponse(id!!, autor.id!!, tipo, texto, fecha, leido, oferta?.toResponse())
}
