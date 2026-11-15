package com.alejandro.gametrader.ui.pantallas.reportes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.ReporteRepository
import com.alejandro.gametrader.datos.remoto.ReportePeticion
import com.alejandro.gametrader.modelo.CategoriaReporte
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.TipoReporte
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_foto_no_valida
import com.alejandro.gametrader.recursos.error_maximo_fotos_reporte
import com.alejandro.gametrader.recursos.error_reportes_limite
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Como mucho 3 fotos por reporte, igual que en la API
const val MAXIMO_FOTOS_REPORTE = 3

// Foto elegida para el reporte. La clave distingue dos fotos aunque tengan los mismos bytes
class FotoReporte(val clave: Long, val bytes: ByteArray)

data class ReportarUiState(
    val categoria: CategoriaReporte? = null,
    val asunto: String = "",
    val descripcion: String = "",
    val fotos: List<FotoReporte> = emptyList(),
    val errorCategoria: ErrorCampo? = null,
    val errorAsunto: ErrorCampo? = null,
    val errorDescripcion: ErrorCampo? = null,
    val enviando: Boolean = false,
    val error: Mensaje? = null,
    val enviado: Boolean = false,
)

// Formulario para reportar un anuncio, un usuario o un problema de la app: el motivo (según el tipo), un asunto,
// una descripción (obligatoria con "Otro") y hasta 3 fotos
class ReportarViewModel(
    val tipo: TipoReporte,
    private val anuncioId: Long?,
    private val usuarioId: Long?,
    private val reportes: ReporteRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(ReportarUiState())
    val estado: StateFlow<ReportarUiState> = _estado.asStateFlow()
    private var siguienteClave = 0L

    fun elegirCategoria(categoria: CategoriaReporte) =
        _estado.update { it.copy(categoria = categoria, errorCategoria = null, errorDescripcion = null, error = null) }
    fun cambiarAsunto(texto: String) = _estado.update { it.copy(asunto = texto, errorAsunto = null, error = null) }
    fun cambiarDescripcion(texto: String) = _estado.update { it.copy(descripcion = texto, errorDescripcion = null, error = null) }

    // Añade las fotos elegidas hasta llegar a 3. Si sobran o alguna no se ha podido leer, se avisa
    fun anadirFotos(fotos: List<ByteArray?>) {
        val validas = fotos.filterNotNull()
        val huecos = (MAXIMO_FOTOS_REPORTE - _estado.value.fotos.size).coerceAtLeast(0)
        val nuevas = validas.take(huecos).map { FotoReporte(siguienteClave++, it) }
        val error = when {
            validas.size > huecos -> Mensaje.DeRecursos(Res.string.error_maximo_fotos_reporte)
            validas.size < fotos.size -> Mensaje.DeRecursos(Res.string.error_foto_no_valida)
            else -> null
        }
        _estado.update { it.copy(fotos = it.fotos + nuevas, error = error) }
    }

    fun quitarFoto(foto: FotoReporte) = _estado.update { it.copy(fotos = it.fotos - foto, error = null) }

    // Cambia los bytes de una foto (por ejemplo, ya girada) sin moverla de su sitio
    fun cambiarFoto(foto: FotoReporte, bytes: ByteArray) = _estado.update { estado ->
        estado.copy(fotos = estado.fotos.map { if (it === foto) FotoReporte(foto.clave, bytes) else it })
    }

    fun enviar() {
        val actual = _estado.value
        if (actual.enviando || actual.enviado) return
        val validado = actual.copy(
            errorCategoria = if (actual.categoria == null) ErrorCampo.OBLIGATORIO else null,
            errorAsunto = Validacion.obligatorio(actual.asunto) ?: Validacion.opcional(actual.asunto, Limites.ASUNTO_REPORTE),
            // "Otro" no dice nada por sí solo: hay que explicarlo
            errorDescripcion = if (actual.categoria == CategoriaReporte.OTRO) {
                Validacion.obligatorio(actual.descripcion) ?: Validacion.opcional(actual.descripcion, Limites.DESCRIPCION_REPORTE)
            } else {
                Validacion.opcional(actual.descripcion, Limites.DESCRIPCION_REPORTE)
            },
        )
        if (listOf(validado.errorCategoria, validado.errorAsunto, validado.errorDescripcion).any { it != null }) {
            _estado.value = validado
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, error = null) }
            try {
                val peticion = ReportePeticion(
                    tipo = tipo,
                    anuncioId = anuncioId,
                    usuarioId = usuarioId,
                    categoria = actual.categoria!!,
                    asunto = actual.asunto.trim(),
                    descripcion = actual.descripcion.trim().ifBlank { null },
                )
                reportes.enviar(peticion, actual.fotos.map { it.bytes })
                _estado.update { it.copy(enviado = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(error = e.aMensaje(mapOf(429 to Res.string.error_reportes_limite))) }
            } finally {
                _estado.update { it.copy(enviando = false) }
            }
        }
    }
}
