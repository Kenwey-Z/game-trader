package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.Favorito
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// Favoritos de la cuenta, guardados en el servidor para verlos igual en el móvil y en el ordenador. Aquí solo se
// guarda en memoria la última lista que ha llegado, y los ids, para pintar el corazón en tarjetas y detalle
class FavoritoRepository(
    private val api: ClienteApi,
    private val preferencias: PreferenciasRepository,
) {
    private val _favoritos = MutableStateFlow<List<Favorito>>(emptyList())
    val favoritos: StateFlow<List<Favorito>> = _favoritos.asStateFlow()

    private val _ids = MutableStateFlow<Set<Long>>(emptySet())
    val ids: StateFlow<Set<Long>> = _ids.asStateFlow()

    // Pide los favoritos a la API. Si falla, el error llega a quien llama (la pantalla enseña "Reintentar")
    suspend fun cargar(): List<Favorito> {
        val lista: List<Favorito> = api.get(RUTA)
        _favoritos.value = lista
        _ids.value = lista.map { it.anuncio.id }.toSet()
        return lista
    }

    // Guarda o quita un favorito. El corazón cambia al momento y, si la API falla, vuelve a como estaba
    suspend fun alternar(anuncio: Anuncio, esFavorito: Boolean) {
        _ids.update { if (esFavorito) it - anuncio.id else it + anuncio.id }
        try {
            if (esFavorito) api.delete("$RUTA/${anuncio.id}") else api.putSinRespuesta("$RUTA/${anuncio.id}")
            if (esFavorito) _favoritos.update { lista -> lista.filter { it.anuncio.id != anuncio.id } }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _ids.update { if (esFavorito) it + anuncio.id else it - anuncio.id }
        }
    }

    // Quita un favorito desde su lista. Si la API falla, el error llega a quien llama y la lista no cambia
    suspend fun quitar(anuncioId: Long) {
        api.delete("$RUTA/$anuncioId")
        _favoritos.update { lista -> lista.filter { it.anuncio.id != anuncioId } }
        _ids.update { it - anuncioId }
    }

    // Sube a la cuenta los favoritos que había en el dispositivo antes de que pasaran al servidor (los deja la
    // migración de la base de datos local) y después borra la lista pendiente. Se llama al entrar en la app; si falla
    // (sin conexión), se queda pendiente para la próxima vez. Un anuncio que ya no existe se salta
    suspend fun subirFavoritosAntiguos() {
        val pendientes = preferencias.actuales.favoritosPorSubir
        if (pendientes.isEmpty()) return
        pendientes.forEach { id ->
            try {
                api.putSinRespuesta("$RUTA/$id")
            } catch (e: ErrorApi) {
                if (e.estado != 404) throw e
            }
        }
        preferencias.borrarFavoritosPorSubir()
    }

    // Al cerrar sesión, los favoritos no pasan a la siguiente cuenta
    fun limpiar() {
        _favoritos.value = emptyList()
        _ids.value = emptySet()
    }

    private companion object {
        const val RUTA = "/api/usuarios/me/favoritos"
    }
}
