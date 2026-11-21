package com.alejandro.gametrader.modelo

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

// Las clases del catálogo tienen los mismos campos que el JSON de la API, así que sirven a la vez
// de modelo de la app y de DTO: no hace falta copiar los datos de una clase a otra

@Serializable
data class Plataforma(
    val id: Long,
    val nombre: String,
    val fabricante: String,
    val anioLanzamiento: Int? = null,
    val modelos: List<Modelo> = emptyList(),
)

// Modelo o versión de una consola: Fat, Slim, Lite...
@Serializable
data class Modelo(
    val id: Long,
    val nombre: String,
)

// Producto ya existente, para sugerir títulos al publicar
@Serializable
data class Producto(
    val id: Long,
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val plataforma: String,
)

@Serializable
data class Vendedor(
    val id: Long,
    val nombre: String,
    val nombreUsuario: String = "",
    val ciudad: String? = null,
    // Relativa (/api/usuarios/3/foto?v=...), o null si no tiene foto de perfil
    val fotoUrl: String? = null,
)

// La url es relativa (/api/fotos/3): el repositorio le pone delante la dirección del servidor
@Serializable
data class FotoAnuncio(
    val id: Long,
    val url: String,
    val posicion: Int,
)

@Serializable
data class Anuncio(
    val id: Long,
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val plataforma: String,
    val modeloId: Long? = null,
    val modelo: String? = null,
    val descripcion: String? = null,
    val precio: Double,
    val conservacion: EstadoConservacion,
    val incluyeCaja: Boolean,
    val incluyeManual: Boolean,
    val estado: EstadoAnuncio,
    val fechaPublicacion: LocalDateTime,
    val fechaVenta: LocalDateTime? = null,
    val vendedor: Vendedor,
    val fotos: List<FotoAnuncio> = emptyList(),
    // Juego del catálogo enlazado, o null si se publicó con el título escrito a mano
    val juego: JuegoCatalogo? = null,
    // Ficha retro: región de la copia (la del juego del catálogo, o la que indicó el vendedor) e insertos
    val region: RegionJuego? = null,
    val incluyeInsertos: Boolean = false,
) {
    // La primera foto es la portada del anuncio
    val fotoPrincipal: FotoAnuncio? get() = fotos.minByOrNull { it.posicion }
}

// Filtros del catálogo. Todos son opcionales: un valor null significa "sin filtro"
@Serializable
data class FiltrosCatalogo(
    val texto: String = "",
    val plataformaId: Long? = null,
    val modeloId: Long? = null,
    val tipo: TipoProducto? = null,
    val conservacion: EstadoConservacion? = null,
    val precioMin: Double? = null,
    val precioMax: Double? = null,
    // Ficha retro
    val region: RegionJuego? = null,
    val completitud: Completitud? = null,
) {
    // Número de filtros aplicados, sin contar el texto, para mostrarlo junto al botón de filtros
    val cantidad: Int get() = listOfNotNull(plataformaId, modeloId, tipo, conservacion, precioMin, precioMax, region, completitud).size

    val vacios: Boolean get() = cantidad == 0 && texto.isBlank()
}
