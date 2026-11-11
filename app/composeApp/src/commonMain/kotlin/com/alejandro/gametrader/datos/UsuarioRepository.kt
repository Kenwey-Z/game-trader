package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.PerfilPeticion
import com.alejandro.gametrader.modelo.Usuario

// Perfil del usuario conectado: se lee y se edita en la API y se actualiza la copia guardada en local
class UsuarioRepository(
    private val api: ClienteApi,
    private val preferencias: PreferenciasRepository,
) {
    suspend fun miPerfil(): Usuario {
        val usuario: Usuario = api.get("/api/usuarios/me")
        preferencias.guardarUsuario(usuario)
        return usuario
    }

    // Interruptor "Aceptar ofertas sobre mi biblioteca" de Ajustes. La API pide también nombre y ciudad
    suspend fun cambiarAceptaOfertas(acepta: Boolean): Usuario {
        val actual: Usuario = api.get("/api/usuarios/me")
        val usuario: Usuario = api.put("/api/usuarios/me", PerfilPeticion(actual.nombre, actual.ciudad, acepta))
        preferencias.guardarUsuario(usuario)
        return usuario
    }

    suspend fun actualizarPerfil(nombre: String, ciudad: String?, biografia: String? = null): Usuario {
        val usuario: Usuario = api.put("/api/usuarios/me", PerfilPeticion(nombre.trim(), ciudad?.trim()?.ifBlank { null }, biografia = biografia?.trim()))
        preferencias.guardarUsuario(usuario)
        return usuario
    }
}
