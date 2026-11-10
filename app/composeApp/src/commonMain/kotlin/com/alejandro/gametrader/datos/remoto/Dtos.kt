package com.alejandro.gametrader.datos.remoto

import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.modelo.Usuario
import kotlinx.serialization.Serializable

// Lo que se envía a la API y lo que devuelve, con los mismos nombres de campo que el JSON

@Serializable
data class ErrorDto(
    val estado: Int,
    val mensaje: String,
    val errores: Map<String, String> = emptyMap(),
)

@Serializable
data class VersionDto(val nombre: String, val version: String)

@Serializable
data class LoginPeticion(val email: String, val contrasena: String)

@Serializable
data class RegistroPeticion(
    val nombre: String,
    val email: String,
    val contrasena: String,
    val ciudad: String?,
)

@Serializable
data class PerfilPeticion(val nombre: String, val ciudad: String?)

@Serializable
data class AuthDto(val token: String, val usuario: Usuario)

// Datos de un anuncio al publicarlo o editarlo
@Serializable
data class AnuncioPeticion(
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val descripcion: String?,
    val precio: Double,
    val conservacion: EstadoConservacion,
    val incluyeCaja: Boolean,
    val incluyeManual: Boolean,
)

@Serializable
data class CambioEstadoPeticion(val estado: EstadoAnuncio)

@Serializable
data class OfertaPeticion(val importe: Double)
