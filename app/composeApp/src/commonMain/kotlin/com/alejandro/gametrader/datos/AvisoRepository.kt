package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.modelo.Aviso

// Mis avisos: reservas canceladas y anuncios nuevos de mi lista de deseos
class AvisoRepository(private val api: ClienteApi) {

    suspend fun misAvisos(): List<Aviso> = api.get("/api/avisos")

    // Al abrir la lista, para que el contador vuelva a cero
    suspend fun marcarLeidos() = api.postSinRespuesta("/api/avisos/leidos")
}
