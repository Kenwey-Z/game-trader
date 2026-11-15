package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.ReportePeticion
import com.alejandro.gametrader.modelo.Reporte

// Reportes de anuncios, usuarios y problemas de la app, y la lista de los míos
class ReporteRepository(private val api: ClienteApi) {

    // Los datos y las fotos (ya preparadas en JPEG) van en la misma petición
    suspend fun enviar(peticion: ReportePeticion, fotos: List<ByteArray>): Reporte =
        api.postConFotos("/api/reportes", "reporte", peticion, fotos)

    suspend fun misReportes(): List<Reporte> = api.get("/api/reportes/mios")
}
