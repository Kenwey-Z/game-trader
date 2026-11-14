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
    val estado: EstadoOferta,
    val fecha: LocalDateTime,
    val comprador: Vendedor,
    val vendedor: Vendedor,
)
