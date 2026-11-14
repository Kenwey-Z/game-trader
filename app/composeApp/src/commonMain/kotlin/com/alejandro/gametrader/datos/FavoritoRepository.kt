package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.local.Favorito
import com.alejandro.gametrader.datos.local.FavoritoDao
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.modelo.Anuncio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

// Un favorito que ha cambiado de precio desde la última vez que se miró
data class CambioPrecio(val anuncioId: Long, val titulo: String, val antes: Double, val ahora: Double)

// Favoritos guardados en el móvil con Room. Se ven también sin conexión
class FavoritoRepository(
    private val dao: FavoritoDao,
    private val anuncios: AnuncioRepository,
) {
    val favoritos: Flow<List<Favorito>> = dao.observarTodos()

    // Ids de los anuncios favoritos, para pintar el corazón relleno en tarjetas y detalle
    val ids: Flow<Set<Long>> = favoritos.map { lista -> lista.map { it.anuncioId }.toSet() }

    suspend fun alternar(anuncio: Anuncio, esFavorito: Boolean) {
        if (esFavorito) dao.borrar(anuncio.id) else dao.guardar(anuncio.aFavorito())
    }

    suspend fun quitar(anuncioId: Long) = dao.borrar(anuncioId)

    // Pone al día los favoritos con la API: si un anuncio ya no existe (404), se quita de la lista sin mostrar
    // ningún error; si sigue existiendo, se actualizan sus datos (precio, estado, foto...). Si el precio ha
    // cambiado, el de antes se guarda en precioAnterior y el cambio se devuelve, para poder avisar
    suspend fun sincronizar(): List<CambioPrecio> {
        val cambios = mutableListOf<CambioPrecio>()
        dao.observarTodos().first().forEach { favorito ->
            try {
                val anuncio = anuncios.detalle(favorito.anuncioId)
                val haCambiado = anuncio.precio != favorito.precio
                if (haCambiado) cambios += CambioPrecio(anuncio.id, anuncio.titulo, favorito.precio, anuncio.precio)
                dao.guardar(
                    anuncio.aFavorito(
                        fechaGuardado = favorito.fechaGuardado,
                        precioAnterior = if (haCambiado) favorito.precio else favorito.precioAnterior,
                    ),
                )
            } catch (e: ErrorApi) {
                if (e.estado == 404) dao.borrar(favorito.anuncioId)
            }
        }
        return cambios
    }

    private fun Anuncio.aFavorito(
        fechaGuardado: Long = Clock.System.now().toEpochMilliseconds(),
        precioAnterior: Double? = null,
    ) = Favorito(
        anuncioId = id,
        titulo = titulo,
        plataforma = plataforma,
        precio = precio,
        conservacion = conservacion.name,
        incluyeCaja = incluyeCaja,
        incluyeManual = incluyeManual,
        rutaFoto = fotoPrincipal?.url,
        fechaGuardado = fechaGuardado,
        estado = estado.name,
        precioAnterior = precioAnterior,
    )
}
