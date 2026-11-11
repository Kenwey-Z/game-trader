package com.alejandro.gametrader.modelo

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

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
)

// Perfil público de un usuario, que también resume su biblioteca en "Descubrir bibliotecas"
@Serializable
data class PerfilPublico(
    val id: Long,
    val nombre: String,
    val ciudad: String? = null,
    val objetosBiblioteca: Long,
    // Null si nadie ha valorado todavía su biblioteca
    val valoracionMedia: Double? = null,
    val numeroValoraciones: Long,
    val aceptaOfertasBiblioteca: Boolean,
    val biografia: String? = null,
    val fotoUrl: String? = null,
)

@Serializable
data class Valoracion(
    val id: Long,
    val autor: Vendedor,
    val puntuacion: Int,
    val comentario: String? = null,
    val fecha: LocalDateTime,
)
