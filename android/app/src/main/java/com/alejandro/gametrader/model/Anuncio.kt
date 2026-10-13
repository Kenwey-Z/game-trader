package com.alejandro.gametrader.model

data class Anuncio(
    val id: Int,
    val titulo: String,
    val plataforma: String,
    val precio: Double,
    val incluyeManual: Boolean,
    val incluyeCaja: Boolean,
    val estadoConservacion: EstadoConservacion
)
enum class EstadoConservacion {
    SIN_ABRIR, COMO_NUEVO, MUY_BUENO, BUENO, ACEPTABLE, PARA_PIEZAS
}
