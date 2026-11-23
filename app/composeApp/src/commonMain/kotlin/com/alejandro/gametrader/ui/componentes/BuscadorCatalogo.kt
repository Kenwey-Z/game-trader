package com.alejandro.gametrader.ui.componentes

import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.modelo.JuegoCatalogo
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_foto_no_valida
import com.alejandro.gametrader.recursos.error_portada_limite
import com.alejandro.gametrader.recursos.error_portada_pendiente
import com.alejandro.gametrader.recursos.error_portada_ya_tiene
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Letras mínimas para buscar en el catálogo (la API tampoco busca con menos) y espera desde la última tecla, para no
// hacer una petición por letra
const val MINIMO_BUSQUEDA_CATALOGO = 2
const val ESPERA_BUSQUEDA_CATALOGO_MS = 350L

// Buscador del catálogo de juegos para los formularios (Vender, Mi biblioteca y Lista de deseos). Cada formulario tiene
// el suyo, dentro de su ViewModel y con su ámbito: al cerrar el formulario se cancela la búsqueda que hubiera
class BuscadorCatalogo(
    private val catalogo: CatalogoRepository,
    private val ambito: CoroutineScope,
) {
    private val _resultados = MutableStateFlow<List<JuegoCatalogo>>(emptyList())
    val resultados: StateFlow<List<JuegoCatalogo>> = _resultados.asStateFlow()

    // En qué punto está la búsqueda, para enseñar "Buscando…" o, si ya ha terminado sin nada, que no está en el catálogo
    private val _estado = MutableStateFlow(EstadoBusquedaCatalogo.SIN_BUSCAR)
    val estado: StateFlow<EstadoBusquedaCatalogo> = _estado.asStateFlow()

    private var busqueda: Job? = null

    // Se llama al escribir en el campo del juego o al cambiar la plataforma. Si falla (sin conexión), simplemente no hay
    // resultados: el título se puede seguir escribiendo a mano
    fun buscar(texto: String, plataformaId: Long?) {
        busqueda?.cancel()
        val limpio = texto.trim()
        if (limpio.length < MINIMO_BUSQUEDA_CATALOGO) {
            _resultados.value = emptyList()
            _estado.value = EstadoBusquedaCatalogo.SIN_BUSCAR
            return
        }
        _estado.value = EstadoBusquedaCatalogo.BUSCANDO
        busqueda = ambito.launch {
            delay(ESPERA_BUSQUEDA_CATALOGO_MS)
            _resultados.value = try {
                catalogo.buscarJuegos(limpio, plataformaId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
            _estado.value = EstadoBusquedaCatalogo.HECHA
        }
    }

    // Al elegir un juego, o al dejar el campo, se dejan de enseñar los resultados
    fun limpiar() {
        busqueda?.cancel()
        _resultados.value = emptyList()
        _estado.value = EstadoBusquedaCatalogo.SIN_BUSCAR
    }

    fun urlCaratula(juego: JuegoCatalogo): String? = catalogo.urlCaratula(juego)

    // ---------- Subir una portada para un juego que no tiene ----------

    private val _envioPortada = MutableStateFlow<EnvioPortada?>(null)
    val envioPortada: StateFlow<EnvioPortada?> = _envioPortada.asStateFlow()

    // Manda la foto elegida (ya convertida en JPEG; null si no se ha podido leer). La portada queda pendiente hasta que
    // un administrador la revisa en la app de gestión: mientras tanto el juego sigue sin carátula
    fun proponerCaratula(juego: JuegoCatalogo, jpg: ByteArray?) {
        if (jpg == null) {
            _envioPortada.value = EnvioPortada(juego.id, EstadoEnvioPortada.ERROR, Mensaje.DeRecursos(Res.string.error_foto_no_valida))
            return
        }
        ambito.launch {
            _envioPortada.value = EnvioPortada(juego.id, EstadoEnvioPortada.ENVIANDO)
            _envioPortada.value = try {
                catalogo.proponerCaratula(juego.id, jpg)
                EnvioPortada(juego.id, EstadoEnvioPortada.ENVIADA)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                EnvioPortada(juego.id, EstadoEnvioPortada.ERROR, mensajeError(e))
            }
        }
    }

    // 409 con portada = pendiente: ya mandó una; 409 sin más: el juego ya tiene carátula; 429: el límite del día
    private fun mensajeError(e: Exception): Mensaje =
        if (e is ErrorApi && e.errores["portada"] == "pendiente") Mensaje.DeRecursos(Res.string.error_portada_pendiente)
        else e.aMensaje(mapOf(409 to Res.string.error_portada_ya_tiene, 429 to Res.string.error_portada_limite))
}

enum class EstadoEnvioPortada { ENVIANDO, ENVIADA, ERROR }

enum class EstadoBusquedaCatalogo { SIN_BUSCAR, BUSCANDO, HECHA }

// Cómo va el envío de una portada: de qué juego es (para enseñarlo solo con ese juego elegido), su estado y el error
data class EnvioPortada(val juegoId: Long, val estado: EstadoEnvioPortada, val error: Mensaje? = null)
