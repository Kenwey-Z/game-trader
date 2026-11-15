package com.alejandro.gametrader.ui.pantallas.biblioteca

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.datos.remoto.ElementoBibliotecaPeticion
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_foto_no_valida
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
    val comentario: String = "",
    // Foto ya subida (url relativa) o nueva (bytes preparados). Solo puede haber una
    val urlFoto: String? = null,
    val fotoNueva: ByteArray? = null,
    val plataformas: List<Plataforma> = emptyList(),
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
) : ViewModel() {

    private val _estado = MutableStateFlow(ElementoUiState())
    val estado: StateFlow<ElementoUiState> = _estado.asStateFlow()

    val editando: Boolean get() = elementoId != null

    init {
        viewModelScope.launch {
            val plataformas = cargarEstado { anuncios.plataformas() }
            if (plataformas is EstadoCarga.Contenido) _estado.update { it.copy(plataformas = plataformas.datos) }
        }
        if (elementoId != null) cargar(elementoId)
    }

    fun cambiarTitulo(texto: String) = _estado.update { it.copy(titulo = texto, errorTitulo = null) }
    fun cambiarTipo(tipo: TipoProducto) = _estado.update { it.copy(tipo = tipo, errorTipo = null) }
    fun cambiarPlataforma(id: Long) = _estado.update { it.copy(plataformaId = id, errorPlataforma = null) }
    fun cambiarConservacion(valor: EstadoConservacion) = _estado.update { it.copy(conservacion = valor, errorConservacion = null) }
    fun cambiarCaja(valor: Boolean) = _estado.update { it.copy(incluyeCaja = valor) }
    fun cambiarManual(valor: Boolean) = _estado.update { it.copy(incluyeManual = valor) }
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
                        carga = EstadoCarga.Contenido(Unit),
                    )
                }
                is EstadoCarga.Error -> _estado.update { it.copy(carga = resultado) }
                EstadoCarga.Cargando -> Unit
            }
        }
    }
}
