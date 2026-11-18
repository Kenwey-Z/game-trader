package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.modelo.JuegoCatalogo

// Catálogo de juegos físicos: el buscador de los formularios. Las carátulas no se guardan en el móvil: se piden a la
// API cuando se van a enseñar, y Coil las guarda en su caché
class CatalogoRepository(private val api: ClienteApi) {

    suspend fun buscarJuegos(texto: String, plataformaId: Long?): List<JuegoCatalogo> =
        api.get("/api/catalogo/juegos", mapOf("texto" to texto, "plataformaId" to plataformaId))

    fun urlCaratula(juego: JuegoCatalogo): String? = juego.caratulaUrl?.let(api::urlCompleta)
}
