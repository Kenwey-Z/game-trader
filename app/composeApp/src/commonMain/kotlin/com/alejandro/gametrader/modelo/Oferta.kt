package com.alejandro.gametrader.modelo

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

// Sobre qué se hace una oferta: un anuncio publicado o un objeto de la biblioteca de alguien
@Serializable
enum class OrigenOferta { ANUNCIO, BIBLIOTECA }

// Una oferta del Buzón, enviada o recibida. Comprador y vendedor van sin email: hablan por el chat
@Serializable
data class Oferta(
    val id: Long,
    val origen: OrigenOferta,
    val anuncioId: Long? = null,
    val elementoBibliotecaId: Long? = null,
    val titulo: String,
    val precioAnuncio: Double? = null,
    val estadoAnuncio: EstadoAnuncio? = null,
    val importe: Double,
    // Precio que propone el vendedor, si ha contraofertado
    val contraoferta: Double? = null,
    // Si se canceló la reserva, el motivo que dio quien la canceló
    val motivoCancelacion: String? = null,
    val estado: EstadoOferta,
    val fecha: LocalDateTime,
    val comprador: Vendedor,
    val vendedor: Vendedor,
)

// Si me toca responder a esta oferta: como vendedor a una pendiente, o como comprador a una contraoferta
fun Oferta.meTocaResponder(miId: Long?): Boolean = when (estado) {
    EstadoOferta.PENDIENTE -> vendedor.id == miId
    EstadoOferta.CONTRAOFERTA -> comprador.id == miId
    else -> false
}
