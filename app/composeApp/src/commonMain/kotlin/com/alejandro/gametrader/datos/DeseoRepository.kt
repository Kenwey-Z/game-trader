package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.DeseoPeticion
import com.alejandro.gametrader.modelo.Deseo

// Lista de deseos: la de un usuario y añadir o quitar juegos de la mía
class DeseoRepository(private val api: ClienteApi) {

    suspend fun deseosDe(usuarioId: Long): List<Deseo> = api.get("/api/usuarios/$usuarioId/deseos")

    suspend fun anadir(peticion: DeseoPeticion): Deseo = api.post("/api/usuarios/me/deseos", peticion)

    suspend fun quitar(id: Long) = api.delete("/api/usuarios/me/deseos/$id")
}
