package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.OfertaPeticion
import com.alejandro.gametrader.modelo.Oferta

// Ofertas: hacerlas sobre un anuncio, ver las enviadas y las recibidas, y aceptarlas o rechazarlas
class OfertaRepository(private val api: ClienteApi) {

    suspend fun ofertarEnAnuncio(anuncioId: Long, importe: Double): Oferta =
        api.post("/api/anuncios/$anuncioId/ofertas", OfertaPeticion(importe))

    suspend fun ofertarEnBiblioteca(elementoId: Long, importe: Double): Oferta =
        api.post("/api/biblioteca/$elementoId/ofertas", OfertaPeticion(importe))

    suspend fun enviadas(): List<Oferta> = api.get("/api/ofertas/enviadas")

    suspend fun recibidas(): List<Oferta> = api.get("/api/ofertas/recibidas")

    suspend fun aceptar(id: Long): Oferta = api.post("/api/ofertas/$id/aceptar")

    suspend fun rechazar(id: Long): Oferta = api.post("/api/ofertas/$id/rechazar")
}
