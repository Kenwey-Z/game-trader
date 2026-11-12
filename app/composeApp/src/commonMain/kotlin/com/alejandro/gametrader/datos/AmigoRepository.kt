package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.modelo.Relacion
import com.alejandro.gametrader.modelo.SolicitudAmistad
import com.alejandro.gametrader.modelo.Vendedor

// Amigos: mi lista, las solicitudes que me han enviado y la relación con otro usuario
class AmigoRepository(private val api: ClienteApi) {

    suspend fun amigos(): List<Vendedor> = api.get("/api/amigos")

    suspend fun solicitudes(): List<SolicitudAmistad> = api.get("/api/amigos/solicitudes")

    suspend fun relacion(usuarioId: Long): Relacion = api.get("/api/amigos/relacion/$usuarioId")

    suspend fun enviarSolicitud(usuarioId: Long): Relacion = api.post("/api/amigos/$usuarioId")

    suspend fun aceptar(solicitudId: Long): Relacion = api.post("/api/amigos/solicitudes/$solicitudId/aceptar")

    suspend fun rechazar(solicitudId: Long) = api.delete("/api/amigos/solicitudes/$solicitudId")

    // Deja de ser amigo de ese usuario, o cancela la solicitud que le envié
    suspend fun eliminar(usuarioId: Long) = api.delete("/api/amigos/$usuarioId")
}
