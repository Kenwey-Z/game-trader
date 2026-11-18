package com.alejandro.gametrader.ui.componentes

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

// cargarEstado convierte cualquier fallo de la carga en EstadoCarga.Error, también cuando la carga pide varias cosas a
// la vez con async. Antes, el fallo de un async llegaba además a la corrutina de fuera (la del ViewModel), que no lo
// capturaba: en Android, abrir el perfil de un usuario que no existe cerraba la app
class CargarEstadoTest {

    @Test
    fun el_fallo_de_un_async_es_un_error_y_no_sale_de_la_carga() = runTest(UnconfinedTestDispatcher()) {
        var sinCapturar: Throwable? = null
        // Como el viewModelScope: un ámbito propio que avisa de lo que no se captura
        val ambito = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(testScheduler) + CoroutineExceptionHandler { _, e -> sinCapturar = e })
        var resultado: EstadoCarga<Int>? = null

        ambito.launch {
            resultado = cargarEstado {
                val bien = async { 1 }
                val mal = async<Int> { throw IllegalStateException("La API ha fallado") }
                bien.await() + mal.await()
            }
        }.join()

        assertIs<EstadoCarga.Error>(resultado)
        assertNull(sinCapturar)
    }

    @Test
    fun una_carga_correcta_es_contenido() = runTest {
        val resultado = cargarEstado {
            val a = async { 2 }
            val b = async { 3 }
            a.await() + b.await()
        }
        assertEquals(EstadoCarga.Contenido(5), resultado)
    }
}
