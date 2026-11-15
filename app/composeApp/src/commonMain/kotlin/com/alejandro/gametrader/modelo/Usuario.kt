package com.alejandro.gametrader.modelo

import kotlinx.serialization.Serializable

enum class Rol { USUARIO, ADMIN }

// El usuario que ha iniciado sesión. Se guarda en local para mantener la sesión al reabrir la app
@Serializable
data class Usuario(
    val id: Long,
    val nombre: String,
    // @usuario, único
    val nombreUsuario: String = "",
    val email: String,
    val ciudad: String? = null,
    val fotoUrl: String? = null,
    val rol: Rol = Rol.USUARIO,
    val aceptaOfertasBiblioteca: Boolean = true,
)
