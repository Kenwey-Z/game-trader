package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.local.Favorito
import com.alejandro.gametrader.datos.local.FavoritoDao
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.modelo.Anuncio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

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

    // Comprueba con la API los favoritos guardados: si un anuncio ya no existe (404), se quita de la lista
    // sin mostrar ningún error; si sigue existiendo, se actualizan sus datos (precio, foto...)
    suspend fun sincronizar(lista: List<Favorito>) {
        lista.forEach { favorito ->
            try {
                dao.guardar(anuncios.detalle(favorito.anuncioId).aFavorito(favorito.fechaGuardado))
            } catch (e: ErrorApi) {
                if (e.estado == 404) dao.borrar(favorito.anuncioId)
            }
        }
    }

    private fun Anuncio.aFavorito(fechaGuardado: Long = Clock.System.now().toEpochMilliseconds()) = Favorito(
        anuncioId = id,
        titulo = titulo,
        plataforma = plataforma,
        precio = precio,
        conservacion = conservacion.name,
        incluyeCaja = incluyeCaja,
        incluyeManual = incluyeManual,
        rutaFoto = fotoPrincipal?.url,
        fechaGuardado = fechaGuardado,
    )
}
