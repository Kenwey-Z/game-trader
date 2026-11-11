package com.alejandro.gametrader.modelo

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

// Sobre qué se hace una oferta: un anuncio publicado o un objeto de la biblioteca de alguien
@Serializable
enum class OrigenOferta { ANUNCIO, BIBLIOTECA }

// Comprador o vendedor de una oferta. El email solo llega cuando la oferta está aceptada
@Serializable
data class Contacto(
    val id: Long,
    val nombre: String,
    val email: String? = null,
)

// Una oferta del Buzón, enviada o recibida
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
    val comprador: Contacto,
    val vendedor: Contacto,
)
