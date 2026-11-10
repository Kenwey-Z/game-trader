package com.alejandro.gametrader.modelo

// Un anuncio tal y como lo muestra la app en el catálogo
data class Anuncio(
    val id: Long,
    val titulo: String,
    val plataforma: String,
    val precio: Double,
    val conservacion: EstadoConservacion,
    val incluyeCaja: Boolean,
    val incluyeManual: Boolean,
    val urlFotoPrincipal: String? = null,
)
