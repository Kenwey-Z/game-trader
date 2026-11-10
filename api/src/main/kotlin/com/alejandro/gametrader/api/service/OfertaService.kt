package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.OfertaRequest
import com.alejandro.gametrader.api.dto.OfertaResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.OfertaRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Reglas de las ofertas: quién puede ofertar, una pendiente por comprador, y qué pasa al aceptar
@Service
class OfertaService(
    private val ofertaRepository: OfertaRepository,
    private val anuncioRepository: AnuncioRepository,
    private val usuarioRepository: UsuarioRepository,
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

        val comprador = usuarioRepository.findById(usuarioId)
            .orElseThrow { ApiException.noEncontrado("El usuario no existe") }
        val oferta = ofertaRepository.save(Oferta(anuncio = anuncio, comprador = comprador, importe = peticion.importe!!))
        return oferta.toResponse()
    }

    @Transactional(readOnly = true)
    fun enviadas(usuarioId: Long): List<OfertaResponse> =
        ofertaRepository.findEnviadas(usuarioId).map { it.toResponse() }

    @Transactional(readOnly = true)
    fun recibidas(usuarioId: Long): List<OfertaResponse> =
        ofertaRepository.findRecibidas(usuarioId).map { it.toResponse() }

    // Al aceptar una oferta, el anuncio pasa a reservado y el resto de ofertas pendientes se rechazan
    @Transactional
    fun aceptar(usuarioId: Long, ofertaId: Long): OfertaResponse {
        val oferta = ofertaPendienteDelVendedor(usuarioId, ofertaId)
        val anuncio = oferta.anuncio
        if (anuncio.estado != EstadoAnuncio.DISPONIBLE) {
            throw ApiException.conflicto("El anuncio ya está reservado o vendido")
        }

        oferta.estado = EstadoOferta.ACEPTADA
        anuncio.estado = EstadoAnuncio.RESERVADO
        ofertaRepository.findByAnuncioIdAndEstado(anuncio.id!!, EstadoOferta.PENDIENTE)
            .filter { it.id != oferta.id }
            .forEach { it.estado = EstadoOferta.RECHAZADA }

        return oferta.toResponse()
    }

    @Transactional
    fun rechazar(usuarioId: Long, ofertaId: Long): OfertaResponse {
        val oferta = ofertaPendienteDelVendedor(usuarioId, ofertaId)
        oferta.estado = EstadoOferta.RECHAZADA
        return oferta.toResponse()
    }

    private fun ofertaPendienteDelVendedor(usuarioId: Long, ofertaId: Long): Oferta {
        val oferta = ofertaRepository.findById(ofertaId)
            .orElseThrow { ApiException.noEncontrado("La oferta no existe") }
        if (oferta.anuncio.vendedor.id != usuarioId) {
            throw ApiException.prohibido("Solo el vendedor puede responder a esta oferta")
        }
        if (oferta.estado != EstadoOferta.PENDIENTE) {
            throw ApiException.conflicto("Esta oferta ya fue respondida")
        }
        return oferta
    }
}
