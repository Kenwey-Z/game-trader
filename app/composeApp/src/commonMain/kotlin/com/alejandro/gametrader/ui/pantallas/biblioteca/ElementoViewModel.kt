package com.alejandro.gametrader.ui.pantallas.biblioteca

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.datos.remoto.ElementoBibliotecaPeticion
import com.alejandro.gametrader.modelo.JuegoCatalogo
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_foto_no_valida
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

data class ElementoUiState(
    val titulo: String = "",
    val tipo: TipoProducto? = null,
    val plataformaId: Long? = null,
    val conservacion: EstadoConservacion? = null,
    val incluyeCaja: Boolean = false,
    val incluyeManual: Boolean = false,
    // Ficha retro: región (si se elige un juego del catálogo, la suya) e insertos
    val region: RegionJuego? = null,
    val incluyeInsertos: Boolean = false,
    val comentario: String = "",
    // Foto ya subida (url relativa) o nueva (bytes preparados). Solo puede haber una
    val urlFoto: String? = null,
    val fotoNueva: ByteArray? = null,
    val plataformas: List<Plataforma> = emptyList(),
    // Juego del catálogo elegido en el buscador. Null si el título se escribe a mano
    val juego: JuegoCatalogo? = null,
    // Lo escrito en el campo del juego del catálogo
    val busquedaJuego: String = "",
    val errorTitulo: ErrorCampo? = null,
    val errorTipo: ErrorCampo? = null,
    val errorPlataforma: ErrorCampo? = null,
    val errorConservacion: ErrorCampo? = null,
    val errorComentario: ErrorCampo? = null,
    val carga: EstadoCarga<Unit> = EstadoCarga.Contenido(Unit),
    val enviando: Boolean = false,
    val error: Mensaje? = null,
    val guardado: Boolean = false,
)

// Formulario para añadir un objeto a mi biblioteca (elementoId = null) o editar uno que ya tengo
class ElementoViewModel(
    private val elementoId: Long?,
    private val bibliotecas: BibliotecaRepository,
    private val anuncios: AnuncioRepository,
    catalogo: CatalogoRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(ElementoUiState())
    val estado: StateFlow<ElementoUiState> = _estado.asStateFlow()

    // Buscador del catálogo de juegos, que se lanza al escribir el título
    val buscador = BuscadorCatalogo(catalogo, viewModelScope)

    val editando: Boolean get() = elementoId != null

    init {
        viewModelScope.launch {
            val plataformas = cargarEstado { anuncios.plataformas() }
            if (plataformas is EstadoCarga.Contenido) _estado.update { it.copy(plataformas = plataformas.datos) }
        }
        if (elementoId != null) cargar(elementoId)
    }

    // Si había un juego del catálogo y se cambia el título a mano, deja de estar enlazado
    fun cambiarTitulo(texto: String) {
        _estado.update { it.copy(titulo = texto, juego = it.juego?.takeIf { juego -> juego.titulo == texto }, errorTitulo = null) }
    }

    // Lo escrito en el campo del juego se busca en el catálogo (de la plataforma elegida, si hay una)
    fun buscarJuego(texto: String) {
        _estado.update { it.copy(busquedaJuego = texto) }
        buscarEnCatalogo()
    }

    // El catálogo solo tiene juegos: si se cambia a consola o accesorio, el juego elegido se quita
    fun cambiarTipo(tipo: TipoProducto) {
        _estado.update { it.copy(tipo = tipo, errorTipo = null, juego = it.juego.takeIf { tipo == TipoProducto.JUEGO }) }
        buscarEnCatalogo()
    }

    fun cambiarPlataforma(id: Long) {
        _estado.update { it.copy(plataformaId = id, errorPlataforma = null, juego = it.juego?.takeIf { juego -> juego.plataformaId == id }) }
        buscarEnCatalogo()
    }

    // Al elegir un juego del catálogo se rellenan el título, el tipo (juego) y la plataforma con los suyos
    fun elegirJuego(juego: JuegoCatalogo) {
        buscador.limpiar()
        _estado.update {
            it.copy(
                titulo = juego.titulo,
                tipo = TipoProducto.JUEGO,
                plataformaId = juego.plataformaId,
                juego = juego,
                region = juego.region,
                busquedaJuego = "",
                errorTitulo = null,
                errorTipo = null,
                errorPlataforma = null,
            )
        }
    }

    fun quitarJuego() = _estado.update { it.copy(juego = null) }

    private fun buscarEnCatalogo() {
        val actual = _estado.value
        if (actual.juego == null && (actual.tipo == null || actual.tipo == TipoProducto.JUEGO)) {
            buscador.buscar(actual.busquedaJuego, actual.plataformaId)
        } else {
            buscador.limpiar()
        }
    }
    fun cambiarConservacion(valor: EstadoConservacion) = _estado.update { it.copy(conservacion = valor, errorConservacion = null) }
    fun cambiarCaja(valor: Boolean) = _estado.update { it.copy(incluyeCaja = valor) }
    fun cambiarManual(valor: Boolean) = _estado.update { it.copy(incluyeManual = valor) }
    fun cambiarInsertos(valor: Boolean) = _estado.update { it.copy(incluyeInsertos = valor) }
    fun cambiarRegion(region: RegionJuego?) = _estado.update { it.copy(region = region) }
    fun cambiarComentario(texto: String) = _estado.update { it.copy(comentario = texto, errorComentario = null) }

    // La foto nueva sustituye a la que hubiera. Si no se ha podido leer, se avisa
    fun elegirFoto(bytes: ByteArray?) = _estado.update {
        if (bytes == null) it.copy(error = Mensaje.DeRecursos(Res.string.error_foto_no_valida))
        else it.copy(fotoNueva = bytes, error = null)
    }

    fun guardar() {
        val actual = _estado.value
        if (actual.enviando) return
        val validado = actual.copy(
            errorTitulo = Validacion.titulo(actual.titulo),
            errorTipo = if (actual.tipo == null) ErrorCampo.OBLIGATORIO else null,
            errorPlataforma = if (actual.plataformaId == null) ErrorCampo.OBLIGATORIO else null,
            errorConservacion = if (actual.conservacion == null) ErrorCampo.OBLIGATORIO else null,
            errorComentario = Validacion.opcional(actual.comentario, Limites.COMENTARIO_BIBLIOTECA),
        )
        if (listOf(validado.errorTitulo, validado.errorTipo, validado.errorPlataforma, validado.errorConservacion, validado.errorComentario).any { it != null }) {
            _estado.value = validado
            return
        }
        val peticion = ElementoBibliotecaPeticion(
            titulo = actual.titulo.trim(),
            tipo = actual.tipo!!,
            plataformaId = actual.plataformaId!!,
            conservacion = actual.conservacion!!,
            incluyeCaja = actual.incluyeCaja,
            incluyeManual = actual.incluyeManual,
            comentario = actual.comentario.trim().ifBlank { null },
            juegoId = actual.juego?.id,
            region = actual.juego?.region ?: actual.region,
            incluyeInsertos = actual.incluyeInsertos,
        )
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, error = null) }
            try {
                val guardado = if (elementoId != null) bibliotecas.editar(elementoId, peticion) else bibliotecas.anadir(peticion)
                actual.fotoNueva?.let { bibliotecas.subirFoto(guardado.id, it) }
                _estado.update { it.copy(guardado = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(error = e.aMensaje()) }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }

    fun urlFoto(rutaRelativa: String): String = bibliotecas.urlFoto(rutaRelativa)

    fun reintentarCarga() {
        if (elementoId != null) cargar(elementoId)
    }

    private fun cargar(id: Long) {
        viewModelScope.launch {
            _estado.update { it.copy(carga = EstadoCarga.Cargando) }
            when (val resultado = cargarEstado { bibliotecas.miBiblioteca().first { it.id == id } }) {
                is EstadoCarga.Contenido -> _estado.update {
                    val elemento = resultado.datos
                    it.copy(
                        titulo = elemento.titulo,
                        tipo = elemento.tipo,
                        plataformaId = elemento.plataformaId,
                        conservacion = elemento.conservacion,
                        incluyeCaja = elemento.incluyeCaja,
                        incluyeManual = elemento.incluyeManual,
                        comentario = elemento.comentario.orEmpty(),
                        urlFoto = elemento.fotoUrl,
                        juego = elemento.juego,
                        region = elemento.region,
                        incluyeInsertos = elemento.incluyeInsertos,
                        carga = EstadoCarga.Contenido(Unit),
                    )
                }
                is EstadoCarga.Error -> _estado.update { it.copy(carga = resultado) }
                EstadoCarga.Cargando -> Unit
            }
        }
    }
}
