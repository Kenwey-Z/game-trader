package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.AnuncioPeticion
import com.alejandro.gametrader.datos.remoto.CambioEstadoPeticion
import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.modelo.EstadoPublicar
import com.alejandro.gametrader.modelo.FiltrosCatalogo
import com.alejandro.gametrader.modelo.FotoAnuncio
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.modelo.Producto

// Catálogo, detalle de anuncios y datos de referencia (plataformas y productos) de la API
class AnuncioRepository(private val api: ClienteApi) {

    // Las plataformas casi nunca cambian: se piden una vez y se guardan en memoria
    private var plataformasEnMemoria: List<Plataforma>? = null

    suspend fun catalogo(filtros: FiltrosCatalogo): List<Anuncio> = api.get(
        "/api/anuncios",
        mapOf(
            "texto" to filtros.texto.trim().ifBlank { null },
            "plataformaId" to filtros.plataformaId,
            "modeloId" to filtros.modeloId,
            "tipo" to filtros.tipo?.name,
            "conservacion" to filtros.conservacion?.name,
            "precioMin" to filtros.precioMin,
            "precioMax" to filtros.precioMax,
            "region" to filtros.region?.name,
            "completitud" to filtros.completitud?.name,
        ),
    )

    suspend fun detalle(id: Long): Anuncio = api.get("/api/anuncios/$id")

    suspend fun plataformas(): List<Plataforma> =
        plataformasEnMemoria ?: api.get<List<Plataforma>>("/api/plataformas").also { plataformasEnMemoria = it }

    suspend fun productos(plataformaId: Long?, texto: String): List<Producto> =
        api.get("/api/productos", mapOf("plataformaId" to plataformaId, "texto" to texto.trim().ifBlank { null }))

    // Mis anuncios, en todos sus estados (también vendidos y retirados)
    suspend fun misAnuncios(): List<Anuncio> = api.get("/api/usuarios/me/anuncios")

    suspend fun publicar(peticion: AnuncioPeticion): Anuncio = api.post("/api/anuncios", peticion)

    // Si ahora mismo puedo publicar o el administrador me lo ha quitado (lo dice mi propio perfil)
    suspend fun estadoPublicar(): EstadoPublicar = api.get("/api/usuarios/me")

    suspend fun actualizar(id: Long, peticion: AnuncioPeticion): Anuncio = api.put("/api/anuncios/$id", peticion)

    suspend fun cambiarEstado(id: Long, estado: EstadoAnuncio): Anuncio =
        api.patch("/api/anuncios/$id/estado", CambioEstadoPeticion(estado))

    suspend fun borrar(id: Long) = api.delete("/api/anuncios/$id")

    // Las fotos se preparan antes en JPEG, así que siempre se suben con ese tipo
    suspend fun subirFoto(anuncioId: Long, bytes: ByteArray): FotoAnuncio =
        api.subirArchivo("/api/anuncios/$anuncioId/fotos", bytes, "foto.jpg", "image/jpeg")

    suspend fun borrarFoto(fotoId: Long) = api.delete("/api/fotos/$fotoId")

    // Dirección completa de una foto, a partir de la ruta relativa que manda la API
    fun urlFoto(rutaRelativa: String): String = api.urlCompleta(rutaRelativa)
}
