package com.alejandro.gametrader.modelo

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

// Un anuncio de mis favoritos, con los mismos campos que el JSON de la API: el anuncio como está ahora, el precio que
// tenía cuando lo guardé (para enseñar si ha bajado o subido) y cuándo lo guardé
@Serializable
data class Favorito(
    val anuncio: Anuncio,
    val precioGuardado: Double,
    val fecha: LocalDateTime,
)
