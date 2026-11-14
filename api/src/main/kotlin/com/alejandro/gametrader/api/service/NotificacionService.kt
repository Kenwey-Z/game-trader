package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.NotificacionesResponse
import com.alejandro.gametrader.api.model.EstadoAmistad
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.repository.AmistadRepository
import com.alejandro.gametrader.api.repository.MensajeRepository
import com.alejandro.gametrader.api.repository.OfertaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Cuántas cosas tiene pendientes el usuario. Son cuatro consultas COUNT, así que la app lo puede pedir a menudo
@Service
class NotificacionService(
    private val mensajeRepository: MensajeRepository,
    private val ofertaRepository: OfertaRepository,
    private val amistadRepository: AmistadRepository,
) {

    @Transactional(readOnly = true)
    fun pendientes(usuarioId: Long) = NotificacionesResponse(
        mensajesNoLeidos = mensajeRepository.contarNoLeidos(usuarioId),
        ofertasPorResponder = ofertaRepository.contarPorResponder(usuarioId),
        contraofertas = ofertaRepository.countByCompradorIdAndEstado(usuarioId, EstadoOferta.CONTRAOFERTA),
        solicitudesAmistad = amistadRepository.countByDestinatarioIdAndEstado(usuarioId, EstadoAmistad.PENDIENTE),
    )
}
