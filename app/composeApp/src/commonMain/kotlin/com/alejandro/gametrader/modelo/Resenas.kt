package com.alejandro.gametrader.modelo

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

// Reseñas de juegos y lista de deseos, con los mismos campos que el JSON de la API

// Puntuación máxima de una reseña: 5 estrellas guardadas en medias estrellas
const val PUNTUACION_MAXIMA_RESENA = 10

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
    val meGustas: Long = 0,
    // Si le he dado "me gusta" yo
    val meGustaAMi: Boolean = false,
    val numeroComentarios: Long = 0,
    // Juego del catálogo enlazado, para enseñar su carátula
    val juego: JuegoCatalogo? = null,
)

// Un comentario a una reseña
@Serializable
data class ComentarioResena(
    val id: Long,
    val autor: Vendedor,
    val texto: String,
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
    // Juego del catálogo enlazado, para enseñar su carátula
    val juego: JuegoCatalogo? = null,
    // Condiciones opcionales: solo cuentan (y avisan) las copias que las cumplen
    val region: RegionJuego? = null,
    val completitudMinima: Completitud? = null,
    val precioMaximo: Double? = null,
)

// Condiciones opcionales de un deseo, para quedarse con los anuncios que las cumplen. Es la misma regla que la de la
// API (Deseo.loCumple), para que la lista enseñe los mismos anuncios que cuenta la tarjeta: quien pide PAL acepta la
// PAL española, la completitud es un mínimo y el precio máximo incluye el propio límite
data class CondicionesDeseo(
    val region: RegionJuego? = null,
    val completitudMinima: Completitud? = null,
    val precioMaximo: Double? = null,
) {
    fun lasCumple(anuncio: Anuncio): Boolean {
        val regionValida = region == null || anuncio.region == region || (region == RegionJuego.PAL && anuncio.region == RegionJuego.PAL_ESP)
        val completitud = completitudDe(anuncio.conservacion, anuncio.incluyeCaja, anuncio.incluyeManual)
        val completitudValida = completitudMinima == null || completitud >= completitudMinima
        val precioValido = precioMaximo == null || anuncio.precio <= precioMaximo
        return regionValida && completitudValida && precioValido
    }
}

val Deseo.condiciones: CondicionesDeseo get() = CondicionesDeseo(region, completitudMinima, precioMaximo)

// La reseña como quedará al pulsar "me gusta", para enseñarlo al momento sin esperar a la API
fun Resena.conMeGustaCambiado(): Resena =
    copy(meGustaAMi = !meGustaAMi, meGustas = (meGustas + if (meGustaAMi) -1 else 1).coerceAtLeast(0))
