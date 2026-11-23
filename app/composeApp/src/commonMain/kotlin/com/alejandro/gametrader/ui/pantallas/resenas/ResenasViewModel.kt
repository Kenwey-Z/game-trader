package com.alejandro.gametrader.ui.pantallas.resenas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.ResenaRepository
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.remoto.ResenaPeticion
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.JuegoCatalogo
import com.alejandro.gametrader.modelo.PUNTUACION_MAXIMA_RESENA
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.modelo.Resena
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.modelo.conMeGustaCambiado
import com.alejandro.gametrader.ui.componentes.BuscadorCatalogo
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import com.alejandro.gametrader.ui.componentes.cargarEstado
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Formulario para escribir una reseña (id = null) o cambiar una mía. Al cambiarla, el juego no se
// puede tocar: la reseña es de ese juego
data class FormularioResena(
    val id: Long? = null,
    val titulo: String = "",
    val plataformaId: Long? = null,
    // Nombre de la plataforma de la reseña que se está cambiando, para enseñarlo sin el desplegable
    val plataforma: String = "",
    // De 1 a 10 medias estrellas; 0 es que todavía no se ha elegido
    val puntuacion: Int = 0,
    val texto: String = "",
    // Juego del catálogo elegido en el buscador: la reseña enseña su carátula. Null si el título se escribe a mano
    val juego: JuegoCatalogo? = null,
    // Lo escrito en el campo del juego del catálogo
    val busquedaJuego: String = "",
    val errorTitulo: ErrorCampo? = null,
    val errorPlataforma: ErrorCampo? = null,
    val sinPuntuacion: Boolean = false,
    val errorTexto: ErrorCampo? = null,
    val enviando: Boolean = false,
    val error: Mensaje? = null,
)

data class ResenasUiState(
    val resenas: EstadoCarga<List<Resena>> = EstadoCarga.Cargando,
    val plataformas: List<Plataforma> = emptyList(),
    // Formulario abierto; null si está cerrado
    val formulario: FormularioResena? = null,
    val errorAccion: Mensaje? = null,
)

// Reseñas de un usuario, con sus "me gusta". Si son las mías, aquí las escribo, las cambio y las borro
class ResenasViewModel(
    private val usuarioId: Long,
    private val resenas: ResenaRepository,
    private val anuncios: AnuncioRepository,
    private val sesion: SesionRepository,
    catalogo: CatalogoRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(ResenasUiState())
    val estado: StateFlow<ResenasUiState> = _estado.asStateFlow()

    // Buscador del catálogo de juegos, que se lanza al escribir el título
    val buscador = BuscadorCatalogo(catalogo, viewModelScope)

    val sonMias: Boolean get() = (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.id == usuarioId

    init {
        // Las plataformas solo hacen falta para escribir reseñas
        if (sonMias) {
            viewModelScope.launch {
                val plataformas = cargarEstado { anuncios.plataformas() }
                if (plataformas is EstadoCarga.Contenido) _estado.update { it.copy(plataformas = plataformas.datos) }
            }
        }
    }

    // Se llama cada vez que se abre la pantalla, también al volver de los comentarios de una reseña
    fun cargar() {
        viewModelScope.launch {
            if (_estado.value.resenas !is EstadoCarga.Contenido) _estado.update { it.copy(resenas = EstadoCarga.Cargando) }
            val cargadas = cargarEstado { resenas.resenasDe(usuarioId) }
            _estado.update { it.copy(resenas = cargadas) }
        }
    }

    fun nuevaResena() = _estado.update { it.copy(formulario = FormularioResena()) }

    fun cambiarResena(resena: Resena) = _estado.update {
        it.copy(
            formulario = FormularioResena(
                id = resena.id,
                titulo = resena.titulo,
                plataformaId = resena.plataformaId,
                plataforma = resena.plataforma,
                puntuacion = resena.puntuacion,
                texto = resena.texto.orEmpty(),
                juego = resena.juego,
            ),
        )
    }

    fun cerrarFormulario() {
        buscador.limpiar()
        _estado.update { if (it.formulario?.enviando == true) it else it.copy(formulario = null) }
    }

    // Si había un juego del catálogo y se cambia el título a mano, deja de estar enlazado
    fun cambiarTitulo(texto: String) {
        formulario { it.copy(titulo = texto, juego = it.juego?.takeIf { juego -> juego.titulo == texto }, errorTitulo = null) }
    }

    // Lo escrito en el campo del juego se busca en el catálogo (de la plataforma elegida, si hay una)
    fun buscarJuego(texto: String) {
        formulario { it.copy(busquedaJuego = texto) }
        buscarEnCatalogo()
    }

    fun cambiarPlataforma(id: Long) {
        formulario { it.copy(plataformaId = id, errorPlataforma = null, juego = it.juego?.takeIf { juego -> juego.plataformaId == id }) }
        buscarEnCatalogo()
    }

    // Al elegir un juego del catálogo se rellenan el título y la plataforma con los suyos; si tiene carátula, la reseña
    // la enseñará
    fun elegirJuego(juego: JuegoCatalogo) {
        buscador.limpiar()
        formulario {
            it.copy(
                titulo = juego.titulo,
                plataformaId = juego.plataformaId,
                plataforma = juego.plataforma,
                juego = juego,
                busquedaJuego = "",
                errorTitulo = null,
                errorPlataforma = null,
            )
        }
    }

    fun quitarJuego() = formulario { it.copy(juego = null) }

    // Solo al escribir una reseña nueva: al cambiar una, el juego no se toca
    private fun buscarEnCatalogo() {
        val actual = _estado.value.formulario ?: return
        if (actual.id == null && actual.juego == null) buscador.buscar(actual.busquedaJuego, actual.plataformaId) else buscador.limpiar()
    }
    fun cambiarPuntuacion(valor: Int) = formulario {
        it.copy(puntuacion = valor.coerceIn(1, PUNTUACION_MAXIMA_RESENA), sinPuntuacion = false)
    }
    fun cambiarTexto(texto: String) = formulario { it.copy(texto = texto, errorTexto = null) }

    fun guardar() {
        val actual = _estado.value.formulario ?: return
        if (actual.enviando) return
        val validado = actual.copy(
            errorTitulo = Validacion.titulo(actual.titulo),
            errorPlataforma = if (actual.plataformaId == null) ErrorCampo.OBLIGATORIO else null,
            sinPuntuacion = actual.puntuacion !in 1..PUNTUACION_MAXIMA_RESENA,
            errorTexto = Validacion.opcional(actual.texto, Limites.RESENA),
        )
        if (validado.errorTitulo != null || validado.errorPlataforma != null || validado.sinPuntuacion || validado.errorTexto != null) {
            formulario { validado }
            return
        }
        val peticion = ResenaPeticion(
            titulo = actual.titulo.trim(),
            tipo = TipoProducto.JUEGO,
            plataformaId = actual.plataformaId!!,
            puntuacion = actual.puntuacion,
            texto = actual.texto.trim().ifBlank { null },
            juegoId = actual.juego?.id,
        )
        viewModelScope.launch {
            formulario { it.copy(enviando = true, error = null) }
            try {
                val guardada = resenas.resenar(peticion)
                // Si ya había reseñado ese juego, la API devuelve la misma reseña cambiada: se quita la
                // anterior y la nueva sale la primera, porque es la más reciente
                _estado.update { estado ->
                    val lista = (estado.resenas as? EstadoCarga.Contenido)?.datos.orEmpty().filterNot { it.id == guardada.id }
                    estado.copy(resenas = EstadoCarga.Contenido(listOf(guardada) + lista), formulario = null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                formulario { it.copy(enviando = false, error = e.aMensaje()) }
            }
        }
    }

    fun borrar(resena: Resena) {
        viewModelScope.launch {
            _estado.update { it.copy(errorAccion = null) }
            try {
                resenas.borrar(resena.id)
                _estado.update { estado ->
                    val lista = (estado.resenas as? EstadoCarga.Contenido)?.datos.orEmpty().filterNot { it.id == resena.id }
                    estado.copy(resenas = EstadoCarga.Contenido(lista))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorAccion = e.aMensaje()) }
            }
        }
    }

    // El "me gusta" cambia al momento. Si la API falla, la reseña vuelve a como estaba
    fun alternarMeGusta(resena: Resena) {
        reemplazar(resena.conMeGustaCambiado())
        viewModelScope.launch {
            val definitiva = try {
                resenas.alternarMeGusta(resena)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                resena
            }
            reemplazar(definitiva)
        }
    }

    private fun reemplazar(resena: Resena) = _estado.update { estado ->
        val lista = (estado.resenas as? EstadoCarga.Contenido)?.datos ?: return@update estado
        estado.copy(resenas = EstadoCarga.Contenido(lista.map { if (it.id == resena.id) resena else it }))
    }

    // Cambia el formulario abierto, si lo hay
    private fun formulario(cambio: (FormularioResena) -> FormularioResena) =
        _estado.update { estado -> estado.formulario?.let { estado.copy(formulario = cambio(it)) } ?: estado }
}
