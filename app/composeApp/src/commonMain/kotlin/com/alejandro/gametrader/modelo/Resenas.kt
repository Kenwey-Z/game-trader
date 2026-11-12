package com.alejandro.gametrader.modelo

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

// Reseñas de juegos y lista de deseos, con los mismos campos que el JSON de la API

// Puntuación máxima de una reseña: 5 estrellas guardadas en medias estrellas
const val PUNTUACION_MAXIMA_RESENA = 10

// Longitud máxima del texto de una reseña, la misma que en la API
const val LONGITUD_MAXIMA_RESENA = 2000

// Reseña de un juego: puntuación de 1 a 10 (medias estrellas) y un texto opcional
@Serializable
data class Resena(
    val id: Long,
    val autor: Vendedor,
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val plataforma: String,
    val puntuacion: Int,
    val texto: String? = null,
    val fecha: LocalDateTime,
)

// Un juego de la lista de deseos, con cuántos anuncios suyos hay ahora a la venta
@Serializable
data class Deseo(
    val id: Long,
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val plataforma: String,
    val anunciosDisponibles: Long = 0,
    val fecha: LocalDateTime,
)
