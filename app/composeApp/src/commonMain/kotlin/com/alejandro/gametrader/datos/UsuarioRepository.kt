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

    // La foto se prepara antes en JPEG, igual que las de los anuncios. Sustituye a la que hubiera
    suspend fun subirFoto(bytes: ByteArray): Usuario {
        val usuario: Usuario = api.subirArchivo("/api/usuarios/me/foto", bytes, "foto.jpg", "image/jpeg")
        preferencias.guardarUsuario(usuario)
        return usuario
    }

    suspend fun quitarFoto(): Usuario {
        api.delete("/api/usuarios/me/foto")
        return miPerfil()
    }

    suspend fun actualizarPerfil(nombre: String, ciudad: String?): Usuario {
        val usuario: Usuario = api.put("/api/usuarios/me", PerfilPeticion(nombre.trim(), ciudad?.trim()?.ifBlank { null }))
        preferencias.guardarUsuario(usuario)
        return usuario
    }
}
