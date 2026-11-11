package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.JuegoPeticion
import com.alejandro.gametrader.datos.remoto.ResenaPeticion
import com.alejandro.gametrader.modelo.Juego
import com.alejandro.gametrader.modelo.Resena
import com.alejandro.gametrader.modelo.Usuario

// Personalización del perfil: foto, juegos favoritos y diario de reseñas
class PerfilRepository(
    private val api: ClienteApi,
    private val preferencias: PreferenciasRepository,
) {
    // La foto se prepara antes en JPEG, igual que las de los anuncios
    suspend fun subirFoto(bytes: ByteArray): Usuario {
        val usuario: Usuario = api.subirArchivo("/api/usuarios/me/foto", bytes, "perfil.jpg", "image/jpeg")
        preferencias.guardarUsuario(usuario)
        return usuario
    }

    suspend fun favoritos(usuarioId: Long): List<Juego> = api.get("/api/usuarios/$usuarioId/favoritos")

    // Sustituye mis favoritos por esta lista, en este orden
    suspend fun guardarFavoritos(juegos: List<JuegoPeticion>): List<Juego> = api.put("/api/usuarios/me/favoritos", juegos)

    suspend fun resenas(usuarioId: Long): List<Resena> = api.get("/api/usuarios/$usuarioId/resenas")

    // Crea mi reseña de ese juego o la cambia si ya lo había reseñado
    suspend fun resenar(peticion: ResenaPeticion): Resena = api.put("/api/usuarios/me/resenas", peticion)

    suspend fun borrarResena(id: Long) = api.delete("/api/usuarios/me/resenas/$id")

    fun urlFoto(rutaRelativa: String): String = api.urlCompleta(rutaRelativa)
}
