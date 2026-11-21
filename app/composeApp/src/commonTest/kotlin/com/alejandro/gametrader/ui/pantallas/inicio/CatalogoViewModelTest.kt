package com.alejandro.gametrader.ui.pantallas.inicio

import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.modelo.Completitud
import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.FavoritoRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.FiltrosCatalogo
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_servidor_apagado
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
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
import kotlin.test.assertIs
import kotlin.test.assertTrue

// Pruebas del catálogo: carga, filtros que llegan a la API, lista vacía, errores y favoritos
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogoViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private val anuncioJson = """
        {"id":1,"titulo":"Super Mario World","tipo":"JUEGO","plataformaId":2,"plataforma":"Super Nintendo",
         "precio":60.0,"conservacion":"COMO_NUEVO","incluyeCaja":true,"incluyeManual":true,"estado":"DISPONIBLE",
         "fechaPublicacion":"2026-10-22T18:40:00","vendedor":{"id":3,"nombre":"Marcos Rey"},
         "fotos":[{"id":7,"url":"/api/fotos/7","posicion":1}]}
    """.trimIndent()

    // Una API falsa que devuelve [anuncios] en el catálogo y una plataforma en /api/plataformas
    private fun TestScope.crear(anuncios: String = "[$anuncioJson]"): Pair<EntornoPrueba, CatalogoViewModel> {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            when (peticion.url.encodedPath) {
                "/api/plataformas" -> json("""[{"id":2,"nombre":"Super Nintendo","fabricante":"Nintendo"}]""")
                else -> json(anuncios)
            }
        }
        val repositorio = AnuncioRepository(entorno.api)
        val viewModel = CatalogoViewModel(repositorio, FavoritoRepository(entorno.api, entorno.preferencias), entorno.preferencias)
        return entorno to viewModel
    }

    @Test
    fun `al abrir carga los anuncios y las plataformas`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear()
        esperarA { viewModel.estado.value.anuncios is EstadoCarga.Contenido && viewModel.estado.value.plataformas.isNotEmpty() }

        val anuncios = (viewModel.estado.value.anuncios as EstadoCarga.Contenido).datos
        assertEquals("Super Mario World", anuncios.single().titulo)
        assertEquals("Super Nintendo", viewModel.estado.value.plataformas.single().nombre)
        assertEquals("http://servidor/api/fotos/7", viewModel.urlFoto(anuncios.single()))
    }

    @Test
    fun `los filtros se envian a la API y se guardan para la proxima vez`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()
        esperarA { viewModel.estado.value.anuncios is EstadoCarga.Contenido }

        viewModel.aplicarFiltros(
            FiltrosCatalogo(
                plataformaId = 2, tipo = TipoProducto.JUEGO, conservacion = EstadoConservacion.BUENO, precioMax = 50.0,
                region = RegionJuego.PAL_ESP, completitud = Completitud.COMPLETO,
            ),
        )
        esperarA { entorno.peticiones.any { it.url.parameters["plataformaId"] == "2" } }

        val parametros = entorno.peticiones.last { it.url.encodedPath == "/api/anuncios" }.url.parameters
        assertEquals("JUEGO", parametros["tipo"])
        assertEquals("BUENO", parametros["conservacion"])
        assertEquals("50.0", parametros["precioMax"])
        assertEquals("PAL_ESP", parametros["region"])
        assertEquals("COMPLETO", parametros["completitud"])
        esperarA { entorno.preferencias.actuales.filtros.plataformaId == 2L }
    }

    @Test
    fun `si el precio minimo es mayor que el maximo se intercambian`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear()

        viewModel.aplicarFiltros(FiltrosCatalogo(precioMin = 80.0, precioMax = 20.0))

        assertEquals(20.0, viewModel.estado.value.filtros.precioMin)
        assertEquals(80.0, viewModel.estado.value.filtros.precioMax)
    }

    @Test
    fun `limpiar los filtros los deja todos vacios`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear()
        viewModel.aplicarFiltros(FiltrosCatalogo(plataformaId = 2, tipo = TipoProducto.CONSOLA))

        viewModel.limpiarFiltros()

        assertTrue(viewModel.estado.value.filtros.vacios)
    }

    @Test
    fun `sin resultados el estado es una lista vacia`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear(anuncios = "[]")
        esperarA { viewModel.estado.value.anuncios is EstadoCarga.Contenido }

        assertTrue((viewModel.estado.value.anuncios as EstadoCarga.Contenido).datos.isEmpty())
    }

    @Test
    fun `si la API no responde se dice que el servidor esta apagado`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { throw IllegalStateException("servidor apagado") }
        val repositorio = AnuncioRepository(entorno.api)
        val viewModel = CatalogoViewModel(repositorio, FavoritoRepository(entorno.api, entorno.preferencias), entorno.preferencias)
        esperarA { viewModel.estado.value.anuncios is EstadoCarga.Error }

        val error = assertIs<EstadoCarga.Error>(viewModel.estado.value.anuncios)
        assertEquals(Mensaje.DeRecursos(Res.string.error_servidor_apagado), error.mensaje)
    }

    @Test
    fun `el corazon guarda y quita el anuncio de favoritos`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()
        esperarA { viewModel.estado.value.anuncios is EstadoCarga.Contenido }
        val anuncio = (viewModel.estado.value.anuncios as EstadoCarga.Contenido).datos.single()

        viewModel.alternarFavorito(anuncio)
        esperarA { 1L in viewModel.idsFavoritos.value }
        esperarA { entorno.peticiones.any { it.method == HttpMethod.Put && it.url.encodedPath == "/api/usuarios/me/favoritos/1" } }

        viewModel.alternarFavorito(anuncio)
        esperarA { viewModel.idsFavoritos.value.isEmpty() }
        esperarA { entorno.peticiones.any { it.method == HttpMethod.Delete && it.url.encodedPath == "/api/usuarios/me/favoritos/1" } }
    }

    @Test
    fun `un error 500 del servidor muestra el estado de error`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json("""{"estado":500,"mensaje":"Error interno"}""", HttpStatusCode.InternalServerError) }
        val repositorio = AnuncioRepository(entorno.api)
        val viewModel = CatalogoViewModel(repositorio, FavoritoRepository(entorno.api, entorno.preferencias), entorno.preferencias)

        esperarA { viewModel.estado.value.anuncios is EstadoCarga.Error }
    }
}
