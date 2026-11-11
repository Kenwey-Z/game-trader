package com.alejandro.gametrader.modelo

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

// Un juego (o consola o accesorio) del catálogo, tal y como sale en favoritos y reseñas
@Serializable
data class Juego(
    val productoId: Long,
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val plataforma: String,
)

// Reseña del diario de juegos. La puntuación va en medias estrellas: 1 = media estrella, 10 = cinco
@Serializable
data class Resena(
    val id: Long,
    val juego: Juego,
    val puntuacion: Int,
    val texto: String? = null,
    val fecha: LocalDateTime,
    val autor: Vendedor,
)
