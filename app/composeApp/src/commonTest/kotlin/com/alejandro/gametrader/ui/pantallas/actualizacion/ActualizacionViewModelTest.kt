package com.alejandro.gametrader.ui.pantallas.actualizacion

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.ActualizacionRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Pruebas de las actualizaciones: solo se ofrece una versión más nueva que la instalada, buscando a mano se
// avisa de que la app está al día, y al actualizar se descarga el APK, se abre el instalador y el aviso sigue abierto
@OptIn(ExperimentalCoroutinesApi::class)
class ActualizacionViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private val apk = byteArrayOf(1, 2, 3, 4)

    // API falsa con la versión 105 publicada. La app instalada tiene el versionCode [instalada]
    private fun TestScope.crear(instalada: Long, alInstalar: (ByteArray) -> Unit = {}): ActualizacionViewModel {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath == "/api/actualizacion/apk") {
                respond(apk, HttpStatusCode.OK, headersOf(HttpHeaders.ContentLength, apk.size.toString()))
            } else {
                json("""{"versionCode":105,"versionName":"Game Trader 1.1.0 (105)","notas":"Comentarios","tamano":4}""")
            }
        }
        return ActualizacionViewModel(ActualizacionRepository(entorno.api, versionActual = { instalada }, plataforma = "android"), alInstalar)
    }

    @Test
    fun `en el ordenador se pide la version de escritorio y se descarga el instalador`() = runTest(UnconfinedTestDispatcher()) {
        var instalado: ByteArray? = null
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath == "/api/actualizacion/escritorio") {
                respond(apk, HttpStatusCode.OK, headersOf(HttpHeaders.ContentLength, apk.size.toString()))
            } else {
                json("""{"versionCode":105,"versionName":"Game Trader 1.3.0 (105)","notas":null,"tamano":4}""")
            }
        }
        val viewModel = ActualizacionViewModel(
            ActualizacionRepository(entorno.api, versionActual = { 102 }, plataforma = "escritorio"),
            instalar = { instalado = it },
        )

        viewModel.buscar()
        esperarA { viewModel.estado.value.disponible != null }
        viewModel.actualizar()
        esperarA { instalado != null }

        assertEquals("escritorio", entorno.peticiones.first().url.parameters["plataforma"])
        assertEquals("/api/actualizacion/escritorio", entorno.peticiones.last().url.encodedPath)
        assertContentEquals(apk, instalado)
    }

    @Test
    fun `se ofrece la version publicada si es mas nueva que la instalada`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = crear(instalada = 102)

        viewModel.buscar()
        esperarA { viewModel.estado.value.disponible != null }

        assertEquals(105, viewModel.estado.value.disponible?.versionCode)
    }

    @Test
    fun `si ya tengo la ultima al buscar a mano se avisa de que esta al dia`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = crear(instalada = 105)

        viewModel.buscar(aMano = true)
        esperarA { viewModel.estado.value.alDia }

        assertNull(viewModel.estado.value.disponible)
    }

    @Test
    fun `al actualizar se descarga el APK y se abre el instalador`() = runTest(UnconfinedTestDispatcher()) {
        var instalado: ByteArray? = null
        val viewModel = crear(instalada = 102) { instalado = it }
        viewModel.buscar()
        esperarA { viewModel.estado.value.disponible != null }

        viewModel.actualizar()
        esperarA { instalado != null }

        assertTrue(apk.contentEquals(instalado))
        esperarA { !viewModel.estado.value.descargando }
        // El aviso sigue abierto, por si Android ha pedido antes el permiso para instalar
        assertEquals(105, viewModel.estado.value.disponible?.versionCode)
    }
}
