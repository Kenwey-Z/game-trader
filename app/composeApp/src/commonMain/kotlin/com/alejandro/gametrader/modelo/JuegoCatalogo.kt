package com.alejandro.gametrader.modelo

import kotlinx.serialization.Serializable

// Región de un juego del catálogo, con los mismos valores que la API y la base de datos
enum class RegionJuego { PAL_ESP, PAL, NTSC_U, NTSC_J, OTRA }

// Un juego del catálogo de juegos físicos (un lanzamiento en una región), con los mismos campos que el JSON de la
// API. caratulaUrl es relativa, como las fotos, y null si no hay carátula
@Serializable
data class JuegoCatalogo(
    val id: Long,
    val titulo: String,
    val plataformaId: Long,
    val plataforma: String,
    val region: RegionJuego,
    val codigoSerie: String? = null,
    val caratulaUrl: String? = null,
)
