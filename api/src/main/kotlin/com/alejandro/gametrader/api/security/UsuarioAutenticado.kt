package com.alejandro.gametrader.api.security

import com.alejandro.gametrader.api.model.Rol

// Lo que la API sabe del usuario que hace la petición, sacado del token JWT
data class UsuarioAutenticado(
    val id: Long,
    val email: String,
    val rol: Rol,
)
