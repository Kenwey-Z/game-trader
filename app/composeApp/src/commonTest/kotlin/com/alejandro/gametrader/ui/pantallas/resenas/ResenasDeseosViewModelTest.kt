package com.alejandro.gametrader.ui.pantallas.resenas

import com.alejandro.gametrader.AUTH_JSON
import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.datos.DeseoRepository
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.ResenaRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.Completitud
import com.alejandro.gametrader.modelo.CondicionesDeseo
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.modelo.condiciones
import io.ktor.http.content.TextContent
import kotlinx.serialization.json.Json
import kotlin.test.assertFalse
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
// y de la lista de deseos (juego repetido, sus condiciones y anuncios del juego exacto que no son míos y las cumplen)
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
        val viewModel = ResenasViewModel(2, ResenaRepository(entorno.api), AnuncioRepository(entorno.api), entorno.sesion, CatalogoRepository(entorno.api))
        viewModel.cargar()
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
        val viewModel = ResenasViewModel(2, ResenaRepository(entorno.api), AnuncioRepository(entorno.api), entorno.sesion, CatalogoRepository(entorno.api))
        viewModel.cargar()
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
        val viewModel = ResenasViewModel(2, ResenaRepository(entorno.api), AnuncioRepository(entorno.api), entorno.sesion, CatalogoRepository(entorno.api))
        viewModel.cargar()
        esperarA { viewModel.estado.value.resenas is EstadoCarga.Contenido }

        viewModel.borrar(viewModel.lista().single())
        esperarA { viewModel.lista().isEmpty() }

        assertNull(viewModel.estado.value.errorAccion)
    }

    @Test
    fun `el feed de amigos pide solo las resenas de mis amigos`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion { json("[${resenaJson(1, 8, "Genial")}]") }
        val viewModel = FeedResenasViewModel(ResenaRepository(entorno.api))
        viewModel.cargar()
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
        val viewModel = DeseosViewModel(2, DeseoRepository(entorno.api), AnuncioRepository(entorno.api), entorno.sesion, CatalogoRepository(entorno.api))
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
    fun `un precio maximo mal escrito no se envia`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion { json("[]") }
        val viewModel = DeseosViewModel(2, DeseoRepository(entorno.api), AnuncioRepository(entorno.api), entorno.sesion, CatalogoRepository(entorno.api))

        viewModel.abrirFormulario()
        viewModel.cambiarTitulo("Chrono Trigger")
        viewModel.cambiarPlataforma(2)
        viewModel.cambiarPrecioMaximo("12,345")
        viewModel.anadir()

        assertEquals(ErrorCampo.IMPORTE_NO_VALIDO, viewModel.estado.value.formulario?.errorPrecio)
        assertTrue(entorno.peticiones.none { it.url.encodedPath == "/api/usuarios/me/deseos" })
    }

    @Test
    fun `el deseo se envia con sus condiciones y pulsar otra vez una condicion la quita`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion { peticion ->
            if (peticion.method == HttpMethod.Post) {
                json("""{"id":9,"titulo":"Chrono Trigger","tipo":"JUEGO","plataformaId":2,"plataforma":"Super Nintendo",
                    "anunciosDisponibles":0,"fecha":"2026-11-21T10:00:00","region":"PAL","completitudMinima":"COMPLETO","precioMaximo":60.0}""")
            } else {
                json("[]")
            }
        }
        val viewModel = DeseosViewModel(2, DeseoRepository(entorno.api), AnuncioRepository(entorno.api), entorno.sesion, CatalogoRepository(entorno.api))
        viewModel.cargar()
        esperarA { viewModel.estado.value.deseos is EstadoCarga.Contenido }

        viewModel.abrirFormulario()
        viewModel.cambiarTitulo("Chrono Trigger")
        viewModel.cambiarPlataforma(2)
        viewModel.cambiarRegion(RegionJuego.NTSC_U)
        viewModel.cambiarRegion(null)
        viewModel.cambiarRegion(RegionJuego.PAL)
        viewModel.cambiarCompletitud(Completitud.COMPLETO)
        viewModel.cambiarPrecioMaximo("60")
        viewModel.anadir()
        esperarA { viewModel.estado.value.formulario == null }

        val cuerpo = (entorno.peticiones.single { it.url.encodedPath == "/api/usuarios/me/deseos" }.body as TextContent).text
        assertTrue(""""region":"PAL"""" in cuerpo)
        assertTrue(""""completitudMinima":"COMPLETO"""" in cuerpo)
        assertTrue(""""precioMaximo":60.0""" in cuerpo)
        val deseo = (viewModel.estado.value.deseos as EstadoCarga.Contenido).datos.single()
        assertEquals(CondicionesDeseo(RegionJuego.PAL, Completitud.COMPLETO, 60.0), deseo.condiciones)
    }

    @Test
    fun `los anuncios de un deseo con condiciones son solo los que las cumplen`() = runTest(UnconfinedTestDispatcher()) {
        // El anuncio 1 es Con caja (40 €), el 2 es Completo pero cuesta 80 € y el 3 es Completo por 40 €
        val completo = anuncioJson(3, "Super Mario 64", 3).replace("\"incluyeManual\":false", "\"incluyeManual\":true")
        val caro = anuncioJson(2, "Super Mario 64", 3).replace("\"incluyeManual\":false", "\"incluyeManual\":true").replace("40.0", "80.0")
        val entorno = entornoConSesion { json("[${anuncioJson(1, "Super Mario 64", 3)},$caro,$completo]") }
        val condiciones = CondicionesDeseo(completitudMinima = Completitud.COMPLETO, precioMaximo = 50.0)
        val viewModel = AnunciosJuegoViewModel("Super Mario 64", 2, AnuncioRepository(entorno.api), entorno.sesion, condiciones)
        esperarA { viewModel.resultado.value is EstadoCarga.Contenido }

        assertEquals(listOf(3L), (viewModel.resultado.value as EstadoCarga.Contenido).datos.map { it.id })
    }

    @Test
    fun `quien pide PAL acepta la PAL espanola pero no al reves`() {
        val pal = CondicionesDeseo(region = RegionJuego.PAL)
        val palEsp = CondicionesDeseo(region = RegionJuego.PAL_ESP)
        val anuncio = Json { ignoreUnknownKeys = true }.decodeFromString<Anuncio>(anuncioJson(1, "Super Mario 64", 3))

        assertTrue(pal.lasCumple(anuncio.copy(region = RegionJuego.PAL_ESP)))
        assertFalse(palEsp.lasCumple(anuncio.copy(region = RegionJuego.PAL)))
        assertFalse(pal.lasCumple(anuncio))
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

    @Test
    fun `el me gusta se ve al momento y se queda con el numero que da la API`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion { peticion ->
            if (peticion.method == HttpMethod.Put) json("""{"meGustas":4,"meGustaAMi":true}""")
            else json("[${resenaJson(1, 8, "Genial")}]")
        }
        val viewModel = FeedResenasViewModel(ResenaRepository(entorno.api))
        viewModel.cargar()
        esperarA { viewModel.estado.value.resenas is EstadoCarga.Contenido }
        val resena = (viewModel.estado.value.resenas as EstadoCarga.Contenido).datos.single()

        viewModel.alternarMeGusta(resena)
        esperarA { (viewModel.estado.value.resenas as EstadoCarga.Contenido).datos.single().meGustas == 4L }

        assertTrue((viewModel.estado.value.resenas as EstadoCarga.Contenido).datos.single().meGustaAMi)
    }

    @Test
    fun `si la API falla el me gusta vuelve a como estaba`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion { peticion ->
            if (peticion.method == HttpMethod.Put) json("""{"estado":500,"mensaje":"Error"}""", HttpStatusCode.InternalServerError)
            else json("[${resenaJson(1, 8, "Genial")}]")
        }
        val viewModel = FeedResenasViewModel(ResenaRepository(entorno.api))
        viewModel.cargar()
        esperarA { viewModel.estado.value.resenas is EstadoCarga.Contenido }
        val resena = (viewModel.estado.value.resenas as EstadoCarga.Contenido).datos.single()

        viewModel.alternarMeGusta(resena)
        esperarA { entorno.peticiones.any { it.method == HttpMethod.Put } }
        esperarA { !(viewModel.estado.value.resenas as EstadoCarga.Contenido).datos.single().meGustaAMi }

        assertEquals(0, (viewModel.estado.value.resenas as EstadoCarga.Contenido).datos.single().meGustas)
    }

    @Test
    fun `un comentario vacio no se envia y uno valido se anade al final`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion { peticion ->
            val ruta = peticion.url.encodedPath
            when {
                peticion.method == HttpMethod.Post && ruta == "/api/resenas/1/comentarios" -> json(
                    """{"id":9,"autor":{"id":2,"nombre":"Laura Pérez"},"texto":"Muy de acuerdo","fecha":"2026-11-12T10:00:00"}""",
                    HttpStatusCode.Created,
                )
                ruta == "/api/resenas/1/comentarios" -> json("[]")
                else -> json(resenaJson(1, 8, "Genial"))
            }
        }
        val viewModel = ComentariosViewModel(1, ResenaRepository(entorno.api), entorno.sesion)
        esperarA { viewModel.estado.value.datos is EstadoCarga.Contenido }

        viewModel.enviar()
        assertEquals(ErrorCampo.OBLIGATORIO, viewModel.estado.value.errorTexto)

        viewModel.cambiarTexto("Muy de acuerdo")
        viewModel.enviar()
        esperarA { (viewModel.estado.value.datos as EstadoCarga.Contenido).datos.comentarios.isNotEmpty() }

        val datos = (viewModel.estado.value.datos as EstadoCarga.Contenido).datos
        assertEquals("Muy de acuerdo", datos.comentarios.single().texto)
        assertEquals(1, datos.resena.numeroComentarios)
        assertEquals("", viewModel.estado.value.texto)
    }

    @Test
    fun `en mi resena puedo borrar los comentarios de otros`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entornoConSesion { peticion ->
            if (peticion.url.encodedPath == "/api/resenas/1/comentarios") {
                json("""[{"id":9,"autor":{"id":3,"nombre":"Marcos"},"texto":"Hola","fecha":"2026-11-12T10:00:00"}]""")
            } else {
                json(resenaJson(1, 8, "Genial"))
            }
        }
        val viewModel = ComentariosViewModel(1, ResenaRepository(entorno.api), entorno.sesion)
        esperarA { viewModel.estado.value.datos is EstadoCarga.Contenido }

        assertTrue(viewModel.puedeBorrar((viewModel.estado.value.datos as EstadoCarga.Contenido).datos.comentarios.single()))
    }
}
