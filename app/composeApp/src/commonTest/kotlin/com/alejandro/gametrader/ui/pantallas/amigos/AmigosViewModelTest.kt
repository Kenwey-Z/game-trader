package com.alejandro.gametrader.ui.pantallas.amigos

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.AmigoRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.RelacionAmistad
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Pruebas de los amigos: la lista con sus solicitudes, aceptar una y el botón de amistad del perfil
@OptIn(ExperimentalCoroutinesApi::class)
class AmigosViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    @Test
    fun `al aceptar una solicitud la persona pasa a la lista de amigos`() = runTest(UnconfinedTestDispatcher()) {
        var aceptada = false
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            val ruta = peticion.url.encodedPath
            when {
                ruta.endsWith("/aceptar") -> {
                    aceptada = true
                    json("""{"relacion":"AMIGOS"}""")
                }
                ruta == "/api/amigos/solicitudes" ->
                    json(if (aceptada) "[]" else """[{"id":5,"usuario":{"id":4,"nombre":"Sara"},"fecha":"2026-11-09T20:15:00"}]""")
                else -> json(if (aceptada) """[{"id":4,"nombre":"Sara"}]""" else "[]")
            }
        }
        val viewModel = AmigosViewModel(AmigoRepository(entorno.api))
        esperarA { viewModel.estado.value.datos is EstadoCarga.Contenido }
        val solicitud = (viewModel.estado.value.datos as EstadoCarga.Contenido).datos.solicitudes.single()

        viewModel.aceptar(solicitud)
        esperarA { (viewModel.estado.value.datos as? EstadoCarga.Contenido)?.datos?.amigos?.isNotEmpty() == true }

        val datos = (viewModel.estado.value.datos as EstadoCarga.Contenido).datos
        assertEquals(listOf("Sara"), datos.amigos.map { it.nombre })
        assertTrue(datos.solicitudes.isEmpty())
    }

    @Test
    fun `desde el perfil se envia una solicitud y el boton cambia`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.method == HttpMethod.Post) json("""{"relacion":"SOLICITUD_ENVIADA","solicitudId":7}""")
            else json("""{"relacion":"NINGUNA"}""")
        }
        val viewModel = RelacionViewModel(4, AmigoRepository(entorno.api))
        esperarA { viewModel.estado.value.relacion != null }
        assertEquals(RelacionAmistad.NINGUNA, viewModel.estado.value.relacion?.relacion)

        viewModel.enviarSolicitud()
        esperarA { viewModel.estado.value.relacion?.relacion == RelacionAmistad.SOLICITUD_ENVIADA }

        assertTrue(entorno.peticiones.any { it.method == HttpMethod.Post && it.url.encodedPath == "/api/amigos/4" })
    }

    @Test
    fun `al dejar de ser amigos la relacion vuelve a ninguna`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.method == HttpMethod.Delete) respond("", HttpStatusCode.NoContent)
            else json("""{"relacion":"AMIGOS"}""")
        }
        val viewModel = RelacionViewModel(3, AmigoRepository(entorno.api))
        esperarA { viewModel.estado.value.relacion?.relacion == RelacionAmistad.AMIGOS }

        viewModel.eliminar()
        esperarA { viewModel.estado.value.relacion?.relacion == RelacionAmistad.NINGUNA }

        assertTrue(entorno.peticiones.any { it.method == HttpMethod.Delete && it.url.encodedPath == "/api/amigos/3" })
    }
}
