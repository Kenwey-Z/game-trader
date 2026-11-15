package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.CancelarReservaPeticion
import com.alejandro.gametrader.datos.remoto.OfertaPeticion
import com.alejandro.gametrader.modelo.Oferta

// Ofertas: hacerlas, ver las enviadas y las recibidas, y responderlas (aceptar, rechazar o contraofertar)
class OfertaRepository(private val api: ClienteApi) {

    suspend fun ofertarEnAnuncio(anuncioId: Long, importe: Double): Oferta =
        api.post("/api/anuncios/$anuncioId/ofertas", OfertaPeticion(importe))

    suspend fun ofertarEnBiblioteca(elementoId: Long, importe: Double): Oferta =
        api.post("/api/biblioteca/$elementoId/ofertas", OfertaPeticion(importe))

    suspend fun enviadas(): List<Oferta> = api.get("/api/ofertas/enviadas")

    suspend fun recibidas(): List<Oferta> = api.get("/api/ofertas/recibidas")

    suspend fun aceptar(id: Long): Oferta = api.post("/api/ofertas/$id/aceptar")

    suspend fun rechazar(id: Long): Oferta = api.post("/api/ofertas/$id/rechazar")

    // El comprador o el vendedor cancelan una reserva (oferta aceptada), con un motivo opcional
    suspend fun cancelar(id: Long, motivo: String?): Oferta = api.post("/api/ofertas/$id/cancelar", CancelarReservaPeticion(motivo?.trim()?.ifBlank { null }))

    // Solo el vendedor, sobre una oferta pendiente: propone otro precio y le toca responder al comprador
    suspend fun contraofertar(id: Long, importe: Double): Oferta = api.post("/api/ofertas/$id/contraofertar", OfertaPeticion(importe))
}
