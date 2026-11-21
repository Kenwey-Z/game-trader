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

// Lo completa que está una copia, para la etiqueta de la ficha retro. Se calcula con la misma regla que la API:
// precintado es la conservación "sin abrir", completo (CIB) es con caja y manual, "con caja" es con caja pero sin manual,
// y suelto es sin caja
enum class Completitud { SUELTO, CON_CAJA, COMPLETO, PRECINTADO }

fun completitudDe(conservacion: EstadoConservacion, incluyeCaja: Boolean, incluyeManual: Boolean): Completitud = when {
    conservacion == EstadoConservacion.SIN_ABRIR -> Completitud.PRECINTADO
    incluyeCaja && incluyeManual -> Completitud.COMPLETO
    incluyeCaja -> Completitud.CON_CAJA
    else -> Completitud.SUELTO
}
