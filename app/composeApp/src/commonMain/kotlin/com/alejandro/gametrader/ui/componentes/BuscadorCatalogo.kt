package com.alejandro.gametrader.ui.componentes

import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.modelo.JuegoCatalogo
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

    private var busqueda: Job? = null

    // Se llama al escribir el título o al cambiar la plataforma. Si falla (sin conexión), simplemente no hay resultados:
    // el título se puede seguir escribiendo a mano
    fun buscar(texto: String, plataformaId: Long?) {
        busqueda?.cancel()
        val limpio = texto.trim()
        if (limpio.length < MINIMO_BUSQUEDA_CATALOGO) {
            _resultados.value = emptyList()
            return
        }
        busqueda = ambito.launch {
            delay(ESPERA_BUSQUEDA_CATALOGO_MS)
            _resultados.value = try {
                catalogo.buscarJuegos(limpio, plataformaId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    // Al elegir un juego, o al dejar el campo, se dejan de enseñar los resultados
    fun limpiar() {
        busqueda?.cancel()
        _resultados.value = emptyList()
    }

    fun urlCaratula(juego: JuegoCatalogo): String? = catalogo.urlCaratula(juego)
}
