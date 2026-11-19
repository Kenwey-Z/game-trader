package com.alejandro.gametrader.modelo

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

// Juegos favoritos que se pueden destacar en una biblioteca, igual que en la API
const val MAXIMO_FAVORITOS = 4

// Un objeto de la biblioteca personal de un usuario, esté o no a la venta
@Serializable
data class ElementoBiblioteca(
    val id: Long,
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val plataforma: String,
    val conservacion: EstadoConservacion,
    val incluyeCaja: Boolean,
    val incluyeManual: Boolean,
    val comentario: String? = null,
    // Relativa, como las fotos de los anuncios. Null si el objeto no tiene foto
    val fotoUrl: String? = null,
    val fechaAlta: LocalDateTime,
    val propietario: Vendedor,
    val propietarioAceptaOfertas: Boolean,
    // Juego favorito: sale arriba de la biblioteca, destacado. Como mucho MAXIMO_FAVORITOS
    val destacado: Boolean = false,
    // Juego del catálogo enlazado: si el objeto no tiene foto, se enseña su carátula
    val juego: JuegoCatalogo? = null,
    val region: RegionJuego? = null,
    val incluyeInsertos: Boolean = false,
)

// Perfil público de un usuario, con el resumen de su biblioteca, sus reseñas y su lista de deseos
@Serializable
data class PerfilPublico(
    val id: Long,
    val nombre: String,
    val nombreUsuario: String = "",
    val ciudad: String? = null,
    val fotoUrl: String? = null,
    val objetosBiblioteca: Long,
    // Null si nadie ha valorado todavía su biblioteca
    val valoracionMedia: Double? = null,
    val numeroValoraciones: Long,
    val aceptaOfertasBiblioteca: Boolean,
    val numeroResenas: Long = 0,
    val numeroDeseos: Long = 0,
)

@Serializable
data class Valoracion(
    val id: Long,
    val autor: Vendedor,
    val puntuacion: Int,
    val comentario: String? = null,
    val fecha: LocalDateTime,
)
