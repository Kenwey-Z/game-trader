package com.alejandro.gametrader.ui.pantallas.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.UsuarioRepository
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.modelo.PerfilPublico
import com.alejandro.gametrader.modelo.Usuario
import com.alejandro.gametrader.modelo.Valoracion
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Perfil del usuario conectado, sus anuncios y las valoraciones de su biblioteca. Los datos del usuario se ven al momento (copia local)
// y se actualizan con la API
class PerfilViewModel(
    private val sesion: SesionRepository,
    private val usuarios: UsuarioRepository,
    private val anuncios: AnuncioRepository,
    private val bibliotecas: BibliotecaRepository,
) : ViewModel() {

    val usuario: StateFlow<Usuario?> = sesion.estado
        .map { (it as? EstadoSesion.Iniciada)?.usuario }
        .stateIn(viewModelScope, SharingStarted.Eagerly, (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario)

    // Mi perfil público, para enseñar la valoración media de mi biblioteca
    private val _miPerfilPublico = MutableStateFlow<PerfilPublico?>(null)
    val miPerfilPublico: StateFlow<PerfilPublico?> = _miPerfilPublico.asStateFlow()

    // Valoraciones que otros han dejado en mi biblioteca, con sus comentarios. Si fallan, la lista se queda vacía
    private val _misValoraciones = MutableStateFlow<List<Valoracion>>(emptyList())
    val misValoraciones: StateFlow<List<Valoracion>> = _misValoraciones.asStateFlow()

    private val _misAnuncios = MutableStateFlow<EstadoCarga<List<Anuncio>>>(EstadoCarga.Cargando)
    val misAnuncios: StateFlow<EstadoCarga<List<Anuncio>>> = _misAnuncios.asStateFlow()

    // Error de la última acción sobre un anuncio (cambiar estado o borrar)
    private val _errorAccion = MutableStateFlow<Mensaje?>(null)
    val errorAccion: StateFlow<Mensaje?> = _errorAccion.asStateFlow()

    init {
        actualizar()
    }

    // Si falla (por ejemplo, sin conexión), se sigue mostrando la copia local sin molestar al usuario
    fun actualizar() {
        viewModelScope.launch { runCatching { usuarios.miPerfil() } }
    }

    // Se llama cada vez que se vuelve al perfil, por si se ha publicado o editado un anuncio o se ha valorado mi biblioteca
    fun cargarAnuncios() {
        viewModelScope.launch {
            if (_misAnuncios.value !is EstadoCarga.Contenido) _misAnuncios.value = EstadoCarga.Cargando
            _misAnuncios.value = cargarEstado { anuncios.misAnuncios() }
            usuario.value?.let { yo ->
                runCatching { bibliotecas.perfil(yo.id) }.onSuccess { _miPerfilPublico.value = it }
                runCatching { bibliotecas.valoraciones(yo.id) }.onSuccess { _misValoraciones.value = it }
            }
        }
    }

    fun cambiarEstado(anuncio: Anuncio, estado: EstadoAnuncio) = accion {
        val actualizado = anuncios.cambiarEstado(anuncio.id, estado)
        reemplazar { lista -> lista.map { if (it.id == actualizado.id) actualizado else it } }
    }

    fun borrar(anuncio: Anuncio) = accion {
        anuncios.borrar(anuncio.id)
        reemplazar { lista -> lista.filterNot { it.id == anuncio.id } }
    }

    fun urlFoto(anuncio: Anuncio): String? = anuncio.fotoPrincipal?.let { anuncios.urlFoto(it.url) }

    fun cerrarSesion() {
        viewModelScope.launch { sesion.cerrarSesion() }
    }

    private fun accion(bloque: suspend () -> Unit) {
        viewModelScope.launch {
            _errorAccion.value = null
            try {
                bloque()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorAccion.value = e.aMensaje()
            }
        }
    }

    private fun reemplazar(cambio: (List<Anuncio>) -> List<Anuncio>) {
        val actual = _misAnuncios.value as? EstadoCarga.Contenido ?: return
        _misAnuncios.value = EstadoCarga.Contenido(cambio(actual.datos))
    }
}
