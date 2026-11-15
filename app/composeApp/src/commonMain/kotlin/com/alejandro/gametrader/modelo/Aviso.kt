package com.alejandro.gametrader.modelo

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

// Un aviso de la pantalla "Avisos", con los mismos campos que el JSON de la API. La app forma el texto según el
// tipo: el título es el juego, y el detalle, el motivo de la cancelación o el precio del anuncio
@Serializable
data class Aviso(
    val id: Long,
    val tipo: TipoAviso,
    val titulo: String,
    val detalle: String? = null,
    val anuncioId: Long? = null,
    val leido: Boolean = false,
    val fecha: LocalDateTime,
)
