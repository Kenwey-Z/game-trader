package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.ResenaPeticion
import com.alejandro.gametrader.modelo.Resena

// Reseñas de juegos: el feed, las de un usuario y escribir, cambiar o borrar las mías
class ResenaRepository(private val api: ClienteApi) {

    // Las últimas reseñas de todos, o solo las de mis amigos
    suspend fun feed(soloAmigos: Boolean): List<Resena> = api.get("/api/resenas", mapOf("soloAmigos" to soloAmigos))

    suspend fun resenasDe(usuarioId: Long): List<Resena> = api.get("/api/usuarios/$usuarioId/resenas")

    // Si ya había reseñado ese juego, la API cambia la reseña en vez de crear otra
    suspend fun resenar(peticion: ResenaPeticion): Resena = api.put("/api/usuarios/me/resenas", peticion)

    suspend fun borrar(id: Long) = api.delete("/api/usuarios/me/resenas/$id")
}
