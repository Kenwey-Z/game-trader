package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.OfertaRequest
import com.alejandro.gametrader.api.dto.OfertaResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.model.TipoMensaje
import com.alejandro.gametrader.api.model.vendedor
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.ElementoBibliotecaRepository
import com.alejandro.gametrader.api.repository.OfertaRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Reglas de las ofertas, sobre anuncios y sobre objetos de bibliotecas: quién puede ofertar,
// una pendiente por comprador, y qué pasa al aceptar. Cada paso queda avisado en el chat entre comprador y
// vendedor, que es donde se ponen de acuerdo (nunca se comparten los emails)
@Service
class OfertaService(
    private val ofertaRepository: OfertaRepository,
    private val anuncioRepository: AnuncioRepository,
    private val elementoRepository: ElementoBibliotecaRepository,
    private val usuarioRepository: UsuarioRepository,
    private val chatService: ChatService,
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
        if (ofertaRepository.existsByAnuncioIdAndCompradorIdAndEstado(anuncioId, usuarioId, EstadoOferta.PENDIENTE)) {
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
        if (ofertaRepository.existsByElementoBibliotecaIdAndCompradorIdAndEstado(elementoId, usuarioId, EstadoOferta.PENDIENTE)) {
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

    // En un anuncio, al aceptar una oferta el anuncio pasa a reservado y el resto de ofertas pendientes
    // se rechazan (y a esos compradores les llega el aviso). En una biblioteca no cambia el estado de nada
    @Transactional
    fun aceptar(usuarioId: Long, ofertaId: Long): OfertaResponse {
        val oferta = ofertaPendienteDelVendedor(usuarioId, ofertaId)
        val anuncio = oferta.anuncio
        if (anuncio != null) {
            if (anuncio.estado != EstadoAnuncio.DISPONIBLE) {
                throw ApiException.conflicto("El anuncio ya está reservado o vendido")
            }
            anuncio.estado = EstadoAnuncio.RESERVADO
            ofertaRepository.findByAnuncioIdAndEstado(anuncio.id!!, EstadoOferta.PENDIENTE)
                .filter { it.id != oferta.id }
                .forEach {
                    it.estado = EstadoOferta.RECHAZADA
                    chatService.avisarOferta(it, TipoMensaje.OFERTA_RECHAZADA)
                }
        }
        oferta.estado = EstadoOferta.ACEPTADA
        chatService.avisarOferta(oferta, TipoMensaje.OFERTA_ACEPTADA)
        return oferta.toResponse()
    }

    @Transactional
    fun rechazar(usuarioId: Long, ofertaId: Long): OfertaResponse {
        val oferta = ofertaPendienteDelVendedor(usuarioId, ofertaId)
        oferta.estado = EstadoOferta.RECHAZADA
        chatService.avisarOferta(oferta, TipoMensaje.OFERTA_RECHAZADA)
        return oferta.toResponse()
    }

    // Las ofertas pendientes se pueden responder aunque el dueño haya desactivado después las de biblioteca
    private fun ofertaPendienteDelVendedor(usuarioId: Long, ofertaId: Long): Oferta {
        val oferta = ofertaRepository.findById(ofertaId)
            .orElseThrow { ApiException.noEncontrado("La oferta no existe") }
        if (oferta.vendedor.id != usuarioId) {
            throw ApiException.prohibido("Solo el vendedor puede responder a esta oferta")
        }
        if (oferta.estado != EstadoOferta.PENDIENTE) {
            throw ApiException.conflicto("Esta oferta ya fue respondida")
        }
        return oferta
    }

    // Guarda la oferta nueva y se la manda al vendedor por el chat
    private fun publicar(oferta: Oferta): OfertaResponse {
        val guardada = ofertaRepository.save(oferta)
        chatService.avisarOferta(guardada, TipoMensaje.OFERTA)
        return guardada.toResponse()
    }

    private fun comprador(usuarioId: Long) =
        usuarioRepository.findById(usuarioId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
}
