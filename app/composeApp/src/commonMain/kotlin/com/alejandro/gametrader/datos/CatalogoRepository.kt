package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.modelo.JuegoCatalogo

// Catálogo de juegos físicos: el buscador de los formularios. Las carátulas no se guardan en el móvil: se piden a la
// API cuando se van a enseñar, y Coil las guarda en su caché
class CatalogoRepository(private val api: ClienteApi) {

    suspend fun buscarJuegos(texto: String, plataformaId: Long?): List<JuegoCatalogo> =
        api.get("/api/catalogo/juegos", mapOf("texto" to texto, "plataformaId" to plataformaId))

    fun urlCaratula(juego: JuegoCatalogo): String? = juego.caratulaUrl?.let(api::urlCompleta)

    // Manda una portada (JPG) para un juego que no tiene. Queda pendiente hasta que un administrador la revisa
    suspend fun proponerCaratula(juegoId: Long, jpg: ByteArray) =
        api.subirArchivoSinRespuesta("/api/catalogo/juegos/$juegoId/caratula", jpg, "portada.jpg", "image/jpeg")
}
