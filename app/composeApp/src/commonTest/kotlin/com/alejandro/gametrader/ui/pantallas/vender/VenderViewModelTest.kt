package com.alejandro.gametrader.ui.pantallas.vender

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.JuegoCatalogo
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_maximo_fotos
import com.alejandro.gametrader.recursos.error_subir_fotos
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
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
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Pruebas del formulario de publicar y editar: validación, subida de fotos y edición
@OptIn(ExperimentalCoroutinesApi::class)
class VenderViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private fun anuncioJson(fotos: String = "") = """
        {"id":20,"titulo":"Super Mario Bros. 3","tipo":"JUEGO","plataformaId":1,"plataforma":"NES","precio":40.0,
         "conservacion":"BUENO","incluyeCaja":false,"incluyeManual":true,"estado":"DISPONIBLE",
         "fechaPublicacion":"2026-11-10T20:00:00","vendedor":{"id":2,"nombre":"Laura"},"fotos":[$fotos]}
    """.trimIndent()

    // API falsa: devuelve el anuncio en publicar, editar y detalle, y una foto nueva en cada subida.
    // Si [fotoQueFalla] no es null, la subida número fotoQueFalla responde con error
    private fun TestScope.crear(anuncioId: Long? = null, fotos: String = "", fotoQueFalla: Int? = null): Pair<EntornoPrueba, VenderViewModel> {
        var fotosSubidas = 0
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            val ruta = peticion.url.encodedPath
            when {
                ruta == "/api/plataformas" -> json("""[{"id":1,"nombre":"NES","fabricante":"Nintendo"}]""")
                ruta.endsWith("/fotos") -> {
                    fotosSubidas++
                    if (fotosSubidas == fotoQueFalla) {
                        json("""{"estado":500,"mensaje":"Error"}""", HttpStatusCode.InternalServerError)
                    } else {
                        json("""{"id":${100 + fotosSubidas},"url":"/api/fotos/${100 + fotosSubidas}","posicion":$fotosSubidas}""", HttpStatusCode.Created)
                    }
                }
                peticion.method == HttpMethod.Delete -> respond("", HttpStatusCode.NoContent)
                else -> json(anuncioJson(fotos))
            }
        }
        return entorno to VenderViewModel(anuncioId, AnuncioRepository(entorno.api), BibliotecaRepository(entorno.api), CatalogoRepository(entorno.api))
    }

    private fun VenderViewModel.rellenar(precio: String = "40") {
        cambiarTitulo("Super Mario Bros. 3")
        cambiarTipo(TipoProducto.JUEGO)
        cambiarPlataforma(1)
        cambiarPrecio(precio)
        cambiarConservacion(EstadoConservacion.BUENO)
    }

    @Test
    fun `sin rellenar nada todos los campos obligatorios dan error y no se envia nada`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()

        viewModel.guardar()

        val estado = viewModel.estado.value
        assertEquals(ErrorCampo.OBLIGATORIO, estado.errorTitulo)
        assertEquals(ErrorCampo.OBLIGATORIO, estado.errorTipo)
        assertEquals(ErrorCampo.OBLIGATORIO, estado.errorPlataforma)
        assertEquals(ErrorCampo.OBLIGATORIO, estado.errorPrecio)
        assertEquals(ErrorCampo.OBLIGATORIO, estado.errorConservacion)
        assertTrue(entorno.peticiones.none { it.url.encodedPath == "/api/anuncios" })
    }

    @Test
    fun `con precio 0 hay error en el precio y no se envia nada`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()
        viewModel.rellenar(precio = "0")

        viewModel.guardar()

        assertEquals(ErrorCampo.IMPORTE_NO_POSITIVO, viewModel.estado.value.errorPrecio)
        assertTrue(entorno.peticiones.none { it.url.encodedPath == "/api/anuncios" })
    }

    @Test
    fun `al publicar se crea el anuncio y se suben sus fotos en orden`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()
        viewModel.rellenar()
        viewModel.anadirFotos(listOf(byteArrayOf(1), byteArrayOf(2), byteArrayOf(3)))

        viewModel.guardar()
        esperarA { viewModel.estado.value.guardadoId != null }

        assertEquals(20L, viewModel.estado.value.guardadoId)
        val rutas = entorno.peticiones.filter { it.method == HttpMethod.Post }.map { "POST ${it.url.encodedPath}" }
        assertEquals(listOf("POST /api/anuncios", "POST /api/anuncios/20/fotos", "POST /api/anuncios/20/fotos", "POST /api/anuncios/20/fotos"), rutas)
    }

    @Test
    fun `una foto girada sustituye a la original sin cambiar de sitio`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear()
        viewModel.anadirFotos(listOf(byteArrayOf(1), byteArrayOf(2), byteArrayOf(3)))
        val segunda = viewModel.estado.value.fotos[1] as FotoFormulario.Nueva

        viewModel.cambiarFotoNueva(segunda, byteArrayOf(9))

        val fotos = viewModel.estado.value.fotos.map { (it as FotoFormulario.Nueva).bytes.single() }
        assertEquals(listOf<Byte>(1, 9, 3), fotos)
        assertEquals(segunda.clave, (viewModel.estado.value.fotos[1] as FotoFormulario.Nueva).clave)
    }

    @Test
    fun `no se pueden anadir mas de 5 fotos`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear()

        viewModel.anadirFotos(List(7) { byteArrayOf(it.toByte()) })

        assertEquals(MAXIMO_FOTOS, viewModel.estado.value.fotos.size)
        assertEquals(Mensaje.DeRecursos(Res.string.error_maximo_fotos), viewModel.estado.value.error)
    }

    @Test
    fun `si falla una foto se avisa y el reintento edita el anuncio en vez de crear otro`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear(fotoQueFalla = 2)
        viewModel.rellenar()
        viewModel.anadirFotos(listOf(byteArrayOf(1), byteArrayOf(2)))

        viewModel.guardar()
        esperarA { viewModel.estado.value.error != null && !viewModel.estado.value.enviando }
        assertEquals(Mensaje.DeRecursos(Res.string.error_subir_fotos), viewModel.estado.value.error)

        viewModel.guardar()
        esperarA { viewModel.estado.value.guardadoId != null }

        val creaciones = entorno.peticiones.count { it.method == HttpMethod.Post && it.url.encodedPath == "/api/anuncios" }
        val ediciones = entorno.peticiones.count { it.method == HttpMethod.Put }
        assertEquals(1, creaciones)
        assertEquals(1, ediciones)
        // La primera foto ya estaba subida: en el reintento solo se sube la que faltaba
        assertEquals(3, entorno.peticiones.count { it.url.encodedPath.endsWith("/fotos") })
    }

    @Test
    fun `al editar se cargan los datos y quitar una foto la borra en la API`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear(anuncioId = 20, fotos = """{"id":7,"url":"/api/fotos/7","posicion":1}""")
        esperarA { viewModel.estado.value.titulo.isNotEmpty() }
        assertIs<EstadoCarga.Contenido<Unit>>(viewModel.estado.value.carga)
        assertEquals("40,00", viewModel.estado.value.precio)

        viewModel.quitarFoto(viewModel.estado.value.fotos.single())
        viewModel.guardar()
        esperarA { viewModel.estado.value.guardadoId != null }

        assertTrue(entorno.peticiones.any { it.method == HttpMethod.Put && it.url.encodedPath == "/api/anuncios/20" })
        assertTrue(entorno.peticiones.any { it.method == HttpMethod.Delete && it.url.encodedPath == "/api/fotos/7" })
    }

    @Test
    fun `al cambiar a juego o de plataforma se borra el modelo`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear()
        viewModel.cambiarTipo(TipoProducto.CONSOLA)
        viewModel.cambiarPlataforma(1)
        viewModel.cambiarModelo(2)

        viewModel.cambiarTipo(TipoProducto.JUEGO)
        assertNull(viewModel.estado.value.modeloId)

        viewModel.cambiarTipo(TipoProducto.CONSOLA)
        viewModel.cambiarModelo(2)
        viewModel.cambiarPlataforma(1)
        assertNull(viewModel.estado.value.modeloId)
    }

    @Test
    fun `el modelo de una consola se envia a la API`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()
        viewModel.rellenar()
        viewModel.cambiarTipo(TipoProducto.CONSOLA)
        viewModel.cambiarModelo(2)

        viewModel.guardar()
        esperarA { viewModel.estado.value.guardadoId != null }

        val publicacion = entorno.peticiones.first { it.method == HttpMethod.Post && it.url.encodedPath == "/api/anuncios" }
        assertTrue((publicacion.body as TextContent).text.contains("\"modeloId\":2"))
    }

    private val zelda = JuegoCatalogo(
        id = 40, titulo = "The Legend of Zelda", plataformaId = 1, plataforma = "NES", region = RegionJuego.PAL,
        caratulaUrl = "/api/catalogo/juegos/40/caratula",
    )

    @Test
    fun `al elegir un juego del catalogo se rellenan titulo tipo y plataforma y se envia su id`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()
        viewModel.cambiarTitulo("zelda")
        viewModel.elegirJuego(zelda)
        viewModel.cambiarPrecio("30")
        viewModel.cambiarConservacion(EstadoConservacion.BUENO)

        val estado = viewModel.estado.value
        assertEquals("The Legend of Zelda", estado.titulo)
        assertEquals(TipoProducto.JUEGO, estado.tipo)
        assertEquals(1L, estado.plataformaId)

        viewModel.guardar()
        esperarA { viewModel.estado.value.guardadoId != null }
        val publicacion = entorno.peticiones.first { it.method == HttpMethod.Post && it.url.encodedPath == "/api/anuncios" }
        assertTrue((publicacion.body as TextContent).text.contains("\"juegoId\":40"))
    }

    @Test
    fun `cambiar el titulo a mano o el tipo quita el juego del catalogo`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear()
        viewModel.elegirJuego(zelda)
        viewModel.cambiarTitulo("The Legend of Zelda edición especial")
        assertNull(viewModel.estado.value.juego)

        viewModel.elegirJuego(zelda)
        viewModel.cambiarTipo(TipoProducto.ACCESORIO)
        assertNull(viewModel.estado.value.juego)
    }

    @Test
    fun `al elegir un juego del catalogo la region es la suya y se envia con los insertos`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()
        viewModel.cambiarRegion(RegionJuego.NTSC_J)
        viewModel.elegirJuego(zelda)
        viewModel.cambiarInsertos(true)
        viewModel.cambiarPrecio("30")
        viewModel.cambiarConservacion(EstadoConservacion.BUENO)
        assertEquals(RegionJuego.PAL, viewModel.estado.value.region)

        viewModel.guardar()
        esperarA { viewModel.estado.value.guardadoId != null }
        val cuerpo = (entorno.peticiones.first { it.method == HttpMethod.Post && it.url.encodedPath == "/api/anuncios" }.body as TextContent).text
        assertTrue(cuerpo.contains("\"region\":\"PAL\""))
        assertTrue(cuerpo.contains("\"incluyeInsertos\":true"))
    }
}
