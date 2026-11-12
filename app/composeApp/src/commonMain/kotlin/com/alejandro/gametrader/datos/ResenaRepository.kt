package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.ComentarioPeticion
import com.alejandro.gametrader.datos.remoto.MeGustaDto
import com.alejandro.gametrader.datos.remoto.ResenaPeticion
import com.alejandro.gametrader.modelo.ComentarioResena
import com.alejandro.gametrader.modelo.Resena

// Reseñas de juegos: el feed, las de un usuario, escribir, cambiar o borrar las mías, darles "me gusta"
// y sus comentarios
class ResenaRepository(private val api: ClienteApi) {

    // Las últimas reseñas de todos, o solo las de mis amigos
    suspend fun feed(soloAmigos: Boolean): List<Resena> = api.get("/api/resenas", mapOf("soloAmigos" to soloAmigos))

    suspend fun resenasDe(usuarioId: Long): List<Resena> = api.get("/api/usuarios/$usuarioId/resenas")

    suspend fun resena(id: Long): Resena = api.get("/api/resenas/$id")

    // Si ya había reseñado ese juego, la API cambia la reseña en vez de crear otra
    suspend fun resenar(peticion: ResenaPeticion): Resena = api.put("/api/usuarios/me/resenas", peticion)

    suspend fun borrar(id: Long) = api.delete("/api/usuarios/me/resenas/$id")

    // Da o quita mi "me gusta" y devuelve la reseña con el número que tiene ahora
    suspend fun alternarMeGusta(resena: Resena): Resena {
        val ruta = "/api/resenas/${resena.id}/me-gusta"
        return if (resena.meGustaAMi) {
            api.delete(ruta)
            resena.copy(meGustas = (resena.meGustas - 1).coerceAtLeast(0), meGustaAMi = false)
        } else {
            val respuesta: MeGustaDto = api.put(ruta, Unit)
            resena.copy(meGustas = respuesta.meGustas, meGustaAMi = true)
        }
    }

    suspend fun comentarios(resenaId: Long): List<ComentarioResena> = api.get("/api/resenas/$resenaId/comentarios")

    suspend fun comentar(resenaId: Long, texto: String): ComentarioResena =
        api.post("/api/resenas/$resenaId/comentarios", ComentarioPeticion(texto.trim()))

    suspend fun borrarComentario(id: Long) = api.delete("/api/comentarios/$id")
}
