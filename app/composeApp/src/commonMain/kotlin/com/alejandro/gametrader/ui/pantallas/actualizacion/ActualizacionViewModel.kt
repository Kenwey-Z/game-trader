package com.alejandro.gametrader.ui.pantallas.actualizacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alejandro.gametrader.datos.ActualizacionRepository
import com.alejandro.gametrader.datos.abrirInstalador
import com.alejandro.gametrader.modelo.Actualizacion
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.aMensaje
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActualizacionUiState(
    // Versión nueva encontrada: mientras no sea null, se ve el diálogo para actualizar
    val disponible: Actualizacion? = null,
    val descargando: Boolean = false,
    // De 0 a 1
    val progreso: Float = 0f,
    val error: Mensaje? = null,
    // Al buscar a mano desde Ajustes sin que haya nada nuevo, se avisa de que ya está al día
    val alDia: Boolean = false,
) {
    val dialogoVisible: Boolean get() = disponible != null || error != null || alDia
}

// Busca actualizaciones al abrir la app y desde Ajustes. Si hay una versión nueva, la descarga a través de la
// API y abre el instalador de Android. [instalar] se cambia en las pruebas, donde no hay instalador
class ActualizacionViewModel(
    private val actualizaciones: ActualizacionRepository,
    private val instalar: (ByteArray) -> Unit = ::abrirInstalador,
) : ViewModel() {

    private val _estado = MutableStateFlow(ActualizacionUiState())
    val estado: StateFlow<ActualizacionUiState> = _estado.asStateFlow()

    // Al abrir la app no se molesta si falla (sin conexión, por ejemplo); buscando a mano sí se avisa
    fun buscar(aMano: Boolean = false) {
        viewModelScope.launch {
            try {
                val nueva = actualizaciones.buscar()
                _estado.update { it.copy(disponible = nueva, alDia = aMano && nueva == null, error = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (aMano) _estado.update { it.copy(error = e.aMensaje()) }
            }
        }
    }

    fun actualizar() {
        if (_estado.value.disponible == null || _estado.value.descargando) return
        viewModelScope.launch {
            _estado.update { it.copy(descargando = true, progreso = 0f, error = null) }
            try {
                val apk = actualizaciones.descargar { progreso -> _estado.update { it.copy(progreso = progreso) } }
                // El aviso no se cierra: si Android pide antes el permiso para instalar, al volver a la app el
                // usuario puede pulsar otra vez "Actualizar". Cuando la versión nueva se instala, la app se reinicia
                instalar(apk)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(error = e.aMensaje()) }
            } finally {
                _estado.update { it.copy(descargando = false) }
            }
        }
    }

    // "Más tarde" o "Cerrar". Mientras se descarga no se puede cerrar
    fun cerrar() = _estado.update { if (it.descargando) it else ActualizacionUiState() }
}
