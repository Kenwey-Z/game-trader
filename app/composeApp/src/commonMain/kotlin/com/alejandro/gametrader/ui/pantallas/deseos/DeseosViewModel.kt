package com.alejandro.gametrader.ui.pantallas.deseos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.datos.DeseoRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.remoto.DeseoPeticion
import com.alejandro.gametrader.modelo.Completitud
import com.alejandro.gametrader.modelo.Deseo
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.JuegoCatalogo
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_deseo_repetido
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

// Formulario para añadir un juego (o una consola o un accesorio) a mi lista de deseos, con sus condiciones opcionales:
// región, completitud mínima y precio máximo (escrito, vacío si da igual)
data class FormularioDeseo(
    val titulo: String = "",
    val tipo: TipoProducto = TipoProducto.JUEGO,
    val plataformaId: Long? = null,
    // Juego del catálogo elegido en el buscador. Null si el título se escribe a mano
    val juego: JuegoCatalogo? = null,
    val region: RegionJuego? = null,
    val completitudMinima: Completitud? = null,
    val precioMaximo: String = "",
    val errorTitulo: ErrorCampo? = null,
    val errorPlataforma: ErrorCampo? = null,
    val errorPrecio: ErrorCampo? = null,
    val enviando: Boolean = false,
    val error: Mensaje? = null,
)

data class DeseosUiState(
    val deseos: EstadoCarga<List<Deseo>> = EstadoCarga.Cargando,
    val plataformas: List<Plataforma> = emptyList(),
    // Formulario abierto; null si está cerrado
    val formulario: FormularioDeseo? = null,
    val errorAccion: Mensaje? = null,
)

// Lista de deseos de un usuario, con los anuncios a la venta de cada juego. Si es la mía, aquí
// añado y quito juegos
class DeseosViewModel(
    private val usuarioId: Long,
    private val deseos: DeseoRepository,
    private val anuncios: AnuncioRepository,
    private val sesion: SesionRepository,
    catalogo: CatalogoRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(DeseosUiState())
    val estado: StateFlow<DeseosUiState> = _estado.asStateFlow()

    // Buscador del catálogo de juegos, que se lanza al escribir el título
    val buscador = BuscadorCatalogo(catalogo, viewModelScope)

    val esMiLista: Boolean get() = (sesion.estado.value as? EstadoSesion.Iniciada)?.usuario?.id == usuarioId

    init {
        if (esMiLista) {
            viewModelScope.launch {
                val plataformas = cargarEstado { anuncios.plataformas() }
                if (plataformas is EstadoCarga.Contenido) _estado.update { it.copy(plataformas = plataformas.datos) }
            }
        }
    }

    // Se llama cada vez que se abre la pantalla, también al volver de ver los anuncios de un juego,
    // por si alguno se ha vendido mientras tanto
    fun cargar() {
        viewModelScope.launch {
            if (_estado.value.deseos !is EstadoCarga.Contenido) _estado.update { it.copy(deseos = EstadoCarga.Cargando) }
            val cargados = cargarEstado { deseos.deseosDe(usuarioId) }
            _estado.update { it.copy(deseos = cargados) }
        }
    }

    fun abrirFormulario() = _estado.update { it.copy(formulario = FormularioDeseo()) }
    fun cerrarFormulario() {
        buscador.limpiar()
        _estado.update { if (it.formulario?.enviando == true) it else it.copy(formulario = null) }
    }

    // Si había un juego del catálogo y se cambia el título a mano, deja de estar enlazado
    fun cambiarTitulo(texto: String) {
        formulario { it.copy(titulo = texto, juego = it.juego?.takeIf { juego -> juego.titulo == texto }, errorTitulo = null) }
        buscarEnCatalogo()
    }

    // El catálogo solo tiene juegos: con consola o accesorio, el juego elegido se quita
    fun cambiarTipo(tipo: TipoProducto) {
        formulario { it.copy(tipo = tipo, juego = it.juego.takeIf { tipo == TipoProducto.JUEGO }) }
        buscarEnCatalogo()
    }

    fun cambiarPlataforma(id: Long) {
        formulario { it.copy(plataformaId = id, errorPlataforma = null, juego = it.juego?.takeIf { juego -> juego.plataformaId == id }) }
        buscarEnCatalogo()
    }

    // Al elegir un juego del catálogo se rellenan el título, el tipo, la plataforma y la región con los suyos. La región
    // se puede quitar después, si cualquier región vale
    fun elegirJuego(juego: JuegoCatalogo) {
        buscador.limpiar()
        formulario {
            it.copy(
                titulo = juego.titulo,
                tipo = TipoProducto.JUEGO,
                plataformaId = juego.plataformaId,
                juego = juego,
                region = juego.region,
                errorTitulo = null,
                errorPlataforma = null,
            )
        }
    }

    // Las condiciones: pulsar la región o la completitud elegidas las quita ("me da igual")
    fun cambiarRegion(region: RegionJuego?) = formulario { it.copy(region = region) }
    fun cambiarCompletitud(completitud: Completitud?) = formulario { it.copy(completitudMinima = completitud) }
    fun cambiarPrecioMaximo(texto: String) = formulario { it.copy(precioMaximo = texto, errorPrecio = null) }

    fun quitarJuego() = formulario { it.copy(juego = null) }

    private fun buscarEnCatalogo() {
        val actual = _estado.value.formulario ?: return
        if (actual.juego == null && actual.tipo == TipoProducto.JUEGO) buscador.buscar(actual.titulo, actual.plataformaId) else buscador.limpiar()
    }

    fun anadir() {
        val actual = _estado.value.formulario ?: return
        if (actual.enviando) return
        val validado = actual.copy(
            errorTitulo = Validacion.titulo(actual.titulo),
            errorPlataforma = if (actual.plataformaId == null) ErrorCampo.OBLIGATORIO else null,
            errorPrecio = Validacion.importeOpcional(actual.precioMaximo),
        )
        if (validado.errorTitulo != null || validado.errorPlataforma != null || validado.errorPrecio != null) {
            formulario { validado }
            return
        }
        val peticion = DeseoPeticion(
            titulo = actual.titulo.trim(),
            tipo = actual.tipo,
            plataformaId = actual.plataformaId!!,
            juegoId = actual.juego?.id,
            region = actual.region,
            completitudMinima = actual.completitudMinima,
            precioMaximo = Validacion.leerImporte(actual.precioMaximo),
        )
        viewModelScope.launch {
            formulario { it.copy(enviando = true, error = null) }
            try {
                val nuevo = deseos.anadir(peticion)
                _estado.update { estado ->
                    val lista = (estado.deseos as? EstadoCarga.Contenido)?.datos.orEmpty()
                    estado.copy(deseos = EstadoCarga.Contenido(listOf(nuevo) + lista), formulario = null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 409: ese juego ya estaba en la lista
                formulario { it.copy(enviando = false, error = e.aMensaje(mapOf(409 to Res.string.error_deseo_repetido))) }
            }
        }
    }

    fun quitar(deseo: Deseo) {
        viewModelScope.launch {
            _estado.update { it.copy(errorAccion = null) }
            try {
                deseos.quitar(deseo.id)
                _estado.update { estado ->
                    val lista = (estado.deseos as? EstadoCarga.Contenido)?.datos.orEmpty().filterNot { it.id == deseo.id }
                    estado.copy(deseos = EstadoCarga.Contenido(lista))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(errorAccion = e.aMensaje()) }
            }
        }
    }

    // Cambia el formulario abierto, si lo hay
    private fun formulario(cambio: (FormularioDeseo) -> FormularioDeseo) =
        _estado.update { estado -> estado.formulario?.let { estado.copy(formulario = cambio(it)) } ?: estado }
}
