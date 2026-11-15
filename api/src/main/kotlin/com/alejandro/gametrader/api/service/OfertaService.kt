package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.OfertaRequest
import com.alejandro.gametrader.api.dto.OfertaResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.model.TipoAviso
import com.alejandro.gametrader.api.model.TipoMensaje
import com.alejandro.gametrader.api.model.quienResponde
import com.alejandro.gametrader.api.model.titulo
import com.alejandro.gametrader.api.model.vendedor
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.ElementoBibliotecaRepository
import com.alejandro.gametrader.api.repository.OfertaRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Ofertas abiertas: esperando al vendedor (PENDIENTE) o al comprador (CONTRAOFERTA)
private val ABIERTAS = listOf(EstadoOferta.PENDIENTE, EstadoOferta.CONTRAOFERTA)

// Reglas de las ofertas, sobre anuncios y sobre objetos de bibliotecas: quién puede ofertar, una abierta por
// comprador, la contraoferta del vendedor y qué pasa al aceptar. Cada paso queda avisado en el chat entre
// comprador y vendedor, que es donde se ponen de acuerdo (nunca se comparten los emails)
@Service
class OfertaService(
    private val ofertaRepository: OfertaRepository,
    private val anuncioRepository: AnuncioRepository,
    private val elementoRepository: ElementoBibliotecaRepository,
    private val usuarioRepository: UsuarioRepository,
    private val chatService: ChatService,
    private val avisoService: AvisoService,
) {

    @Transactional
    fun crear(usuarioId: Long, anuncioId: Long, peticion: OfertaRequest): OfertaResponse {
        val anuncio = anuncioRepository.findById(anuncioId)
            .orElseThrow { ApiException.noEncontrado("El anuncio no existe") }

        if (anuncio.vendedor.id == usuarioId) {
            throw ApiException.conflicto("No puedes hacer una oferta a tu propio anuncio")
        }
        if (anuncio.estado != EstadoAnuncio.DISPONIBLE) {
            throw ApiException.conflicto("Este anuncio ya no admite ofertas")
        }
        if (ofertaRepository.existsByAnuncioIdAndCompradorIdAndEstadoIn(anuncioId, usuarioId, ABIERTAS)) {
            throw ApiException.conflicto("Ya tienes una oferta pendiente en este anuncio")
        }
        val oferta = Oferta(anuncio = anuncio, comprador = comprador(usuarioId), importe = peticion.importe!!)
        return publicar(oferta)
    }

    // Igual que en un anuncio, pero si el dueño tiene desactivadas las ofertas de biblioteca se rechaza
    @Transactional
    fun crearEnBiblioteca(usuarioId: Long, elementoId: Long, peticion: OfertaRequest): OfertaResponse {
        val elemento = elementoRepository.findById(elementoId)
            .orElseThrow { ApiException.noEncontrado("El objeto de la biblioteca no existe") }

        if (elemento.usuario.id == usuarioId) {
            throw ApiException.conflicto("No puedes hacer una oferta a tu propia biblioteca")
        }
        if (!elemento.usuario.aceptaOfertasBiblioteca) {
            // La app reconoce este caso por el campo "biblioteca", igual que la cuenta bloqueada por "cuenta"
            throw ApiException(
                HttpStatus.CONFLICT,
                "Este usuario no acepta ofertas sobre su biblioteca",
                mapOf("biblioteca" to "no_acepta_ofertas"),
            )
        }
        if (ofertaRepository.existsByElementoBibliotecaIdAndCompradorIdAndEstadoIn(elementoId, usuarioId, ABIERTAS)) {
            throw ApiException.conflicto("Ya tienes una oferta pendiente sobre este objeto")
        }
        val oferta = Oferta(elementoBiblioteca = elemento, comprador = comprador(usuarioId), importe = peticion.importe!!)
        return publicar(oferta)
    }

    @Transactional(readOnly = true)
    fun enviadas(usuarioId: Long): List<OfertaResponse> =
        ofertaRepository.findEnviadas(usuarioId).map { it.toResponse() }

    @Transactional(readOnly = true)
    fun recibidas(usuarioId: Long): List<OfertaResponse> =
        ofertaRepository.findRecibidas(usuarioId).map { it.toResponse() }

    // El vendedor propone otro precio en vez de aceptar o rechazar. Ahora le toca responder al comprador
    @Transactional
    fun contraofertar(usuarioId: Long, ofertaId: Long, peticion: OfertaRequest): OfertaResponse {
        val oferta = ofertaPorResponder(usuarioId, ofertaId)
        if (oferta.estado != EstadoOferta.PENDIENTE) {
            throw ApiException.conflicto("Solo se puede contraofertar una oferta pendiente")
        }
        if (oferta.anuncio?.let { it.estado != EstadoAnuncio.DISPONIBLE } == true) {
            throw ApiException.conflicto("El anuncio ya está reservado o vendido")
        }
        val importe = peticion.importe!!
        if (importe.compareTo(oferta.importe) == 0) {
            throw ApiException.peticionIncorrecta("La contraoferta tiene que ser distinta de la oferta")
        }
        oferta.contraoferta = importe
        oferta.estado = EstadoOferta.CONTRAOFERTA
        chatService.avisarOferta(oferta, TipoMensaje.CONTRAOFERTA, oferta.vendedor)
        return oferta.toResponse()
    }

    // Acepta quien tiene que responder: el vendedor una oferta pendiente, o el comprador la contraoferta (y
    // entonces el precio acordado es el de la contraoferta). En un anuncio, el anuncio pasa a reservado y el
    // resto de ofertas abiertas se rechazan (y a esos compradores les llega el aviso). En una biblioteca no
    // cambia el estado de nada
    @Transactional
    fun aceptar(usuarioId: Long, ofertaId: Long): OfertaResponse {
        val oferta = ofertaPorResponder(usuarioId, ofertaId)
        val anuncio = oferta.anuncio
        if (anuncio != null) {
            if (anuncio.estado != EstadoAnuncio.DISPONIBLE) {
                throw ApiException.conflicto("El anuncio ya está reservado o vendido")
            }
            anuncio.estado = EstadoAnuncio.RESERVADO
            ofertaRepository.findByAnuncioIdAndEstadoIn(anuncio.id!!, ABIERTAS)
                .filter { it.id != oferta.id }
                .forEach {
                    it.estado = EstadoOferta.RECHAZADA
                    chatService.avisarOferta(it, TipoMensaje.OFERTA_RECHAZADA, anuncio.vendedor)
                }
        }
        val quien = oferta.quienResponde!!
        oferta.estado = EstadoOferta.ACEPTADA
        chatService.avisarOferta(oferta, TipoMensaje.OFERTA_ACEPTADA, quien)
        return oferta.toResponse()
    }

    @Transactional
    fun rechazar(usuarioId: Long, ofertaId: Long): OfertaResponse {
        val oferta = ofertaPorResponder(usuarioId, ofertaId)
        val quien = oferta.quienResponde!!
        oferta.estado = EstadoOferta.RECHAZADA
        chatService.avisarOferta(oferta, TipoMensaje.OFERTA_RECHAZADA, quien)
        return oferta.toResponse()
    }

    // Cualquiera de los dos puede cancelar una reserva (una oferta aceptada), con un motivo opcional. El anuncio
    // vuelve a estar disponible (si no se ha vendido ya), queda el aviso en el chat y al otro le llega un aviso
    @Transactional
    fun cancelar(usuarioId: Long, ofertaId: Long, motivo: String?): OfertaResponse {
        val oferta = ofertaRepository.findById(ofertaId)
            .orElseThrow { ApiException.noEncontrado("La oferta no existe") }
        val quien = when (usuarioId) {
            oferta.comprador.id -> oferta.comprador
            oferta.vendedor.id -> oferta.vendedor
            else -> throw ApiException.prohibido("Solo el comprador o el vendedor pueden cancelar la reserva")
        }
        if (oferta.estado != EstadoOferta.ACEPTADA) {
            throw ApiException.conflicto("Solo se puede cancelar una oferta aceptada")
        }
        val anuncio = oferta.anuncio
        if (anuncio?.estado == EstadoAnuncio.VENDIDO) {
            throw ApiException.conflicto("El anuncio ya está vendido")
        }
        anuncio?.estado = EstadoAnuncio.DISPONIBLE
        oferta.estado = EstadoOferta.CANCELADA
        oferta.motivoCancelacion = motivo?.trim()?.ifBlank { null }
        chatService.avisarOferta(oferta, TipoMensaje.OFERTA_CANCELADA, quien)
        val otro = if (quien.id == oferta.comprador.id) oferta.vendedor else oferta.comprador
        avisoService.avisar(otro, TipoAviso.RESERVA_CANCELADA, oferta.titulo, oferta.motivoCancelacion, anuncio)
        return oferta.toResponse()
    }

    // Solo puede responder a quien le toca. Las ofertas abiertas se pueden responder aunque el dueño haya
    // desactivado después las de biblioteca
    private fun ofertaPorResponder(usuarioId: Long, ofertaId: Long): Oferta {
        val oferta = ofertaRepository.findById(ofertaId)
            .orElseThrow { ApiException.noEncontrado("La oferta no existe") }
        val quien = oferta.quienResponde ?: throw ApiException.conflicto("Esta oferta ya fue respondida")
        if (quien.id != usuarioId) {
            throw ApiException.prohibido("No te toca responder a esta oferta")
        }
        return oferta
    }

    // Guarda la oferta nueva y se la manda al vendedor por el chat
    private fun publicar(oferta: Oferta): OfertaResponse {
        val guardada = ofertaRepository.save(oferta)
        chatService.avisarOferta(guardada, TipoMensaje.OFERTA, guardada.comprador)
        return guardada.toResponse()
    }

    private fun comprador(usuarioId: Long) =
        usuarioRepository.findById(usuarioId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
}
