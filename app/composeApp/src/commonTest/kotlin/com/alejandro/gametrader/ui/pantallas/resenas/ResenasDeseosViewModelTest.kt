package com.alejandro.gametrader.ui.pantallas.resenas

import com.alejandro.gametrader.AUTH_JSON
import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.DeseoRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.ResenaRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_deseo_repetido
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.formatearEstrellas
import com.alejandro.gametrader.ui.pantallas.deseos.AnunciosJuegoViewModel
import com.alejandro.gametrader.ui.pantallas.deseos.DeseosViewModel
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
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
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Pruebas de las reseñas (validar, reseñar dos veces el mismo juego y borrar), del feed (Todos y Amigos)
// y de la lista de deseos (juego repetido y anuncios del juego exacto que no son míos)
@OptIn(ExperimentalCoroutinesApi::class)
class ResenasDeseosViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private fun resenaJson(id: Int, puntuacion: Int, texto: String) = """
        {"id":$id,"autor":{"id":2,"nombre":"Laura Pérez"},"titulo":"Chrono Trigger","tipo":"JUEGO","plataformaId":2,
         "plataforma":"Super Nintendo","puntuacion":$puntuacion,"texto":"$texto","fecha":"2026-11-10T21:00:00"}
    """.trimIndent()

    private fun anuncioJson(id: Int, titulo: String, vendedorId: Int) = """
        {"id":$id,"titulo":"$titulo","tipo":"JUEGO","plataformaId":2,"plataforma":"Super Nintendo","precio":40.0,
         "conservacion":"BUENO","incluyeCaja":true,"incluyeManual":false,"estado":"DISPONIBLE","fechaPublicacion":"2026-11-01T10:00:00",
         "vendedor":{"id":$vendedorId,"nombre":"Alguien"},"fotos":[]}
    """.trimIndent()

    // Entorno con la sesión de Laura (id 2) ya iniciada: lo que responda la API lo decide [responder]
    private suspend fun TestScope.entornoConSesion(
        responder: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): EntornoPrueba {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath == "/api/auth/login") json(AUTH_JSON) else responder(peticion)
        }
        entorno.sesion.iniciarSesion("laura@test.com", "retro2026")
        esperarA { entorno.sesion.estado.value is EstadoSesion.Iniciada }
        return entorno
    }

    private fun ResenasViewModel.lista() = (estado.value.resenas as EstadoCarga.Contenido).datos

    @Test
    fun `las medias estrellas se escriben con coma`() {
        assertEquals("4,5", formatearEstrellas(9))
        assertEquals("4", formatearEstrellas(8))
        assertEquals("0,5", formatearEstrellas(1))
    }

    @Test
    fun `una resena sin juego ni estrellas no se envia`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion { json("[]") }
        val viewModel = ResenasViewModel(2, ResenaRepository(entorno.api), AnuncioRepository(entorno.api), entorno.sesion)
        esperarA { viewModel.estado.value.resenas is EstadoCarga.Contenido }

        viewModel.nuevaResena()
        viewModel.guardar()

        val formulario = viewModel.estado.value.formulario!!
        assertEquals(ErrorCampo.OBLIGATORIO, formulario.errorTitulo)
        assertEquals(ErrorCampo.OBLIGATORIO, formulario.errorPlataforma)
        assertTrue(formulario.sinPuntuacion)
        assertTrue(entorno.peticiones.none { it.method == HttpMethod.Put })
    }

    @Test
    fun `resenar otra vez el mismo juego cambia la resena de la lista en vez de duplicarla`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion { peticion ->
            if (peticion.method == HttpMethod.Put) json(resenaJson(1, 9, "Mejor de lo que recordaba"))
            else json("[${resenaJson(1, 6, "Bien")}]")
        }
        val viewModel = ResenasViewModel(2, ResenaRepository(entorno.api), AnuncioRepository(entorno.api), entorno.sesion)
        esperarA { viewModel.estado.value.resenas is EstadoCarga.Contenido }
        assertTrue(viewModel.sonMias)

        viewModel.nuevaResena()
        viewModel.cambiarTitulo("Chrono Trigger")
        viewModel.cambiarPlataforma(2)
        viewModel.cambiarPuntuacion(9)
        viewModel.guardar()
        esperarA { viewModel.estado.value.formulario == null }

        assertEquals(9, viewModel.lista().single().puntuacion)
    }

    @Test
    fun `al borrar una resena desaparece de la lista`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion { peticion ->
            if (peticion.method == HttpMethod.Delete) json("", HttpStatusCode.NoContent)
            else json("[${resenaJson(1, 6, "Bien")}]")
        }
        val viewModel = ResenasViewModel(2, ResenaRepository(entorno.api), AnuncioRepository(entorno.api), entorno.sesion)
        esperarA { viewModel.estado.value.resenas is EstadoCarga.Contenido }

        viewModel.borrar(viewModel.lista().single())
        esperarA { viewModel.lista().isEmpty() }

        assertNull(viewModel.estado.value.errorAccion)
    }

    @Test
    fun `el feed de amigos pide solo las resenas de mis amigos`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion { json("[${resenaJson(1, 8, "Genial")}]") }
        val viewModel = FeedResenasViewModel(ResenaRepository(entorno.api))
        esperarA { viewModel.estado.value.resenas is EstadoCarga.Contenido }

        viewModel.elegirSoloAmigos(true)
        esperarA { entorno.peticiones.any { it.url.parameters["soloAmigos"] == "true" } }
        esperarA { viewModel.estado.value.resenas is EstadoCarga.Contenido }

        assertTrue(viewModel.estado.value.soloAmigos)
    }

    @Test
    fun `un juego repetido en la lista de deseos muestra su mensaje traducido`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion { peticion ->
            if (peticion.method == HttpMethod.Post) {
                json("""{"estado":409,"mensaje":"Ese juego ya está en tu lista de deseos"}""", HttpStatusCode.Conflict)
            } else {
                json("[]")
            }
        }
        val viewModel = DeseosViewModel(2, DeseoRepository(entorno.api), AnuncioRepository(entorno.api), entorno.sesion)
        viewModel.cargar()
        esperarA { viewModel.estado.value.deseos is EstadoCarga.Contenido }

        viewModel.abrirFormulario()
        viewModel.cambiarTitulo("Chrono Trigger")
        viewModel.cambiarPlataforma(2)
        viewModel.anadir()
        esperarA { viewModel.estado.value.formulario?.error != null }

        assertEquals(Mensaje.DeRecursos(Res.string.error_deseo_repetido), viewModel.estado.value.formulario?.error)
    }

    @Test
    fun `los anuncios de un deseo son los de ese titulo exacto y no los mios`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion {
            json("[${anuncioJson(1, "Super Mario 64", 3)},${anuncioJson(2, "Super Mario 64 DS", 3)},${anuncioJson(3, "Super Mario 64", 2)}]")
        }
        val viewModel = AnunciosJuegoViewModel("Super Mario 64", 2, AnuncioRepository(entorno.api), entorno.sesion)
        esperarA { viewModel.resultado.value is EstadoCarga.Contenido }

        assertEquals(listOf(1L), (viewModel.resultado.value as EstadoCarga.Contenido).datos.map { it.id })
    }
}
