package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.NuevaConversacionPeticion
import com.alejandro.gametrader.datos.remoto.NuevoMensajePeticion
import com.alejandro.gametrader.modelo.Conversacion
import com.alejandro.gametrader.modelo.MensajeChat

// Chat: mis conversaciones, abrir una con otro usuario, y leer y enviar mensajes
class ChatRepository(private val api: ClienteApi) {

    suspend fun conversaciones(): List<Conversacion> = api.get("/api/conversaciones")

    suspend fun abrirCon(usuarioId: Long): Conversacion = api.post("/api/conversaciones", NuevaConversacionPeticion(usuarioId))

    // Solo los mensajes posteriores a desdeId: la pantalla del chat lo usa para pedir los nuevos
    suspend fun mensajes(conversacionId: Long, desdeId: Long = 0): List<MensajeChat> =
        api.get("/api/conversaciones/$conversacionId/mensajes", mapOf("desdeId" to desdeId))

    suspend fun enviar(conversacionId: Long, texto: String): MensajeChat =
        api.post("/api/conversaciones/$conversacionId/mensajes", NuevoMensajePeticion(texto.trim()))
}
