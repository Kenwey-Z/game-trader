package com.alejandro.gametrader.ui.pantallas.biblioteca

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.datos.OfertaRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_maximo_favoritos
import com.alejandro.gametrader.recursos.error_no_acepta_ofertas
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Pruebas de la biblioteca: perfil público (carga y valorar), biblioteca de otro usuario (ofertar, también
// con el interruptor desactivado), juegos favoritos de la mía y el formulario para añadir un objeto
@OptIn(ExperimentalCoroutinesApi::class)
class BibliotecaViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private val elementoJson = """
        {"id":1,"titulo":"Super Nintendo","tipo":"CONSOLA","plataformaId":2,"plataforma":"Super Nintendo",
         "conservacion":"MUY_BUENO","incluyeCaja":true,"incluyeManual":true,"fechaAlta":"2026-09-01T10:00:00",
         "propietario":{"id":2,"nombre":"Laura"},"propietarioAceptaOfertas":true,"destacado":true}
    """.trimIndent()

    private fun perfilJson(media: String) =
        """{"id":2,"nombre":"Laura","ciudad":"A Coruña","objetosBiblioteca":1,"valoracionMedia":$media,"numeroValoraciones":2,"aceptaOfertasBiblioteca":true,"numeroResenas":3,"numeroDeseos":1}"""

    private val ofertaJson = """
        {"id":9,"origen":"BIBLIOTECA","elementoBibliotecaId":1,"titulo":"Super Nintendo","importe":80.0,"estado":"PENDIENTE",
         "fecha":"2026-11-10T21:00:00","comprador":{"id":3,"nombre":"Marcos"},"vendedor":{"id":2,"nombre":"Laura"}}
    """.trimIndent()

    // API falsa con el perfil público y la biblioteca de Laura. Tras valorar, la media pasa de 4,5 a 4,0.
    // Si [noAcepta] es true, las ofertas sobre su biblioteca se rechazan como hace la API real
    private fun TestScope.crearEntorno(noAcepta: Boolean = false): EntornoPrueba {
        var valorada = false
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            val ruta = peticion.url.encodedPath
            when {
                ruta == "/api/usuarios/2/valoraciones" && peticion.method == HttpMethod.Put -> {
                    valorada = true
                    json("""{"id":5,"autor":{"id":3,"nombre":"Marcos"},"puntuacion":4,"fecha":"2026-11-10T21:00:00"}""")
                }
                ruta == "/api/usuarios/2/valoraciones" -> json("[]")
                ruta == "/api/usuarios/2/biblioteca" -> json("[$elementoJson]")
                ruta == "/api/usuarios/2" -> json(perfilJson(if (valorada) "4.0" else "4.5"))
                ruta == "/api/anuncios" -> json("[]")
                ruta == "/api/biblioteca/1/ofertas" -> if (noAcepta) {
                    json(
                        """{"estado":409,"mensaje":"Este usuario no acepta ofertas sobre su biblioteca","errores":{"biblioteca":"no_acepta_ofertas"}}""",
                        HttpStatusCode.Conflict,
                    )
                } else {
                    json(ofertaJson, HttpStatusCode.Created)
                }
                else -> json("[]")
            }
        }
        return entorno
    }

    // El perfil público se carga al abrir la pantalla, no al crear el ViewModel
    private fun TestScope.crearPerfil(): PerfilPublicoViewModel {
        val entorno = crearEntorno()
        return PerfilPublicoViewModel(2, BibliotecaRepository(entorno.api), entorno.sesion).also { it.cargar() }
    }

    private fun TestScope.crearBiblioteca(noAcepta: Boolean = false): BibliotecaUsuarioViewModel {
        val entorno = crearEntorno(noAcepta)
        return BibliotecaUsuarioViewModel(2, BibliotecaRepository(entorno.api), OfertaRepository(entorno.api), entorno.sesion)
    }

    private fun PerfilPublicoViewModel.datos() = (estado.value.datos as EstadoCarga.Contenido).datos
    private fun BibliotecaUsuarioViewModel.elementos() = (estado.value.datos as EstadoCarga.Contenido).datos.elementos

    @Test
    fun `el perfil publico carga los datos con los contadores de resenas y deseos`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = crearPerfil()
        esperarA { viewModel.estado.value.datos is EstadoCarga.Contenido }

        assertEquals("Laura", viewModel.datos().perfil.nombre)
        assertEquals(4.5, viewModel.datos().perfil.valoracionMedia)
        assertEquals(3, viewModel.datos().perfil.numeroResenas)
        assertEquals(1, viewModel.datos().perfil.numeroDeseos)
    }

    @Test
    fun `la biblioteca de otro usuario se carga en su propia pantalla`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = crearBiblioteca()
        esperarA { viewModel.estado.value.datos is EstadoCarga.Contenido }

        assertEquals("Super Nintendo", viewModel.elementos().single().titulo)
        assertTrue(viewModel.elementos().single().destacado)
    }

    @Test
    fun `al valorar se cierra el dialogo y se actualiza la media`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = crearPerfil()
        esperarA { viewModel.estado.value.datos is EstadoCarga.Contenido }
        viewModel.abrirValoracion()

        viewModel.valorar(4, "")
        esperarA { (viewModel.estado.value.datos as? EstadoCarga.Contenido)?.datos?.perfil?.valoracionMedia == 4.0 }

        assertEquals(false, viewModel.estado.value.valorando)
    }

    @Test
    fun `una oferta sobre un objeto queda marcada como enviada`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = crearBiblioteca()
        esperarA { viewModel.estado.value.datos is EstadoCarga.Contenido }
        viewModel.abrirOferta(viewModel.elementos().single())

        viewModel.ofertar(80.0)
        esperarA { 1L in viewModel.estado.value.ofertasEnviadas }

        assertNull(viewModel.estado.value.ofertandoA)
    }

    @Test
    fun `si el dueno ha desactivado las ofertas se muestra su mensaje traducido`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = crearBiblioteca(noAcepta = true)
        esperarA { viewModel.estado.value.datos is EstadoCarga.Contenido }
        viewModel.abrirOferta(viewModel.elementos().single())

        viewModel.ofertar(80.0)
        esperarA { viewModel.estado.value.errorOferta != null && !viewModel.estado.value.enviandoOferta }

        assertEquals(Mensaje.DeRecursos(Res.string.error_no_acepta_ofertas), viewModel.estado.value.errorOferta)
        assertTrue(viewModel.estado.value.ofertasEnviadas.isEmpty())
    }

    @Test
    fun `con 4 favoritos no se puede marcar otro y no se llama a la API`() = runTest(UnconfinedTestDispatcher()) {
        val favoritos = (1..4).joinToString(",") { elementoJson.replace("\"id\":1,", "\"id\":$it,") }
        val noFavorito = elementoJson.replace("\"id\":1,", "\"id\":5,").replace("\"destacado\":true", "\"destacado\":false")
        val entorno = EntornoPrueba(backgroundScope) { json("[$favoritos,$noFavorito]") }
        val viewModel = MiBibliotecaViewModel(BibliotecaRepository(entorno.api))
        viewModel.cargar()
        esperarA { viewModel.elementos.value is EstadoCarga.Contenido }

        viewModel.alternarFavorito((viewModel.elementos.value as EstadoCarga.Contenido).datos.last())

        assertEquals(Mensaje.DeRecursos(Res.string.error_maximo_favoritos), viewModel.errorAccion.value)
        assertTrue(entorno.peticiones.none { it.url.encodedPath.endsWith("/destacado") })
    }

    @Test
    fun `quitar un favorito se envia a la API aunque ya haya 4`() = runTest(UnconfinedTestDispatcher()) {
        val favoritos = (1..4).joinToString(",") { elementoJson.replace("\"id\":1,", "\"id\":$it,") }
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath.endsWith("/destacado")) json(elementoJson.replace("\"destacado\":true", "\"destacado\":false"))
            else json("[$favoritos]")
        }
        val viewModel = MiBibliotecaViewModel(BibliotecaRepository(entorno.api))
        viewModel.cargar()
        esperarA { viewModel.elementos.value is EstadoCarga.Contenido }

        viewModel.alternarFavorito((viewModel.elementos.value as EstadoCarga.Contenido).datos.first())
        esperarA { entorno.peticiones.any { it.method == HttpMethod.Put && it.url.encodedPath == "/api/usuarios/me/biblioteca/1/destacado" } }

        assertNull(viewModel.errorAccion.value)
    }

    @Test
    fun `el juego se busca en su propio campo y no al escribir el titulo`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json("[]") }
        val viewModel = ElementoViewModel(null, BibliotecaRepository(entorno.api), AnuncioRepository(entorno.api), CatalogoRepository(entorno.api))
        val busquedas = { entorno.peticiones.filter { it.url.encodedPath == "/api/catalogo/juegos" } }

        viewModel.cambiarTitulo("Chrono Trigger")
        assertTrue(busquedas().isEmpty())

        viewModel.cambiarPlataforma(2)
        viewModel.buscarJuego("chrono")
        esperarA { busquedas().isNotEmpty() }

        assertEquals("chrono", busquedas().last().url.parameters["texto"])
        assertEquals("2", busquedas().last().url.parameters["plataformaId"])
        assertEquals("Chrono Trigger", viewModel.estado.value.titulo)
    }

    @Test
    fun `al anadir un objeto se validan los campos y se envia a mi biblioteca`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath == "/api/plataformas") json("""[{"id":2,"nombre":"Super Nintendo","fabricante":"Nintendo"}]""")
            else json(elementoJson, HttpStatusCode.Created)
        }
        val viewModel = ElementoViewModel(null, BibliotecaRepository(entorno.api), AnuncioRepository(entorno.api), CatalogoRepository(entorno.api))

        viewModel.guardar()
        assertEquals(ErrorCampo.OBLIGATORIO, viewModel.estado.value.errorTitulo)
        assertEquals(ErrorCampo.OBLIGATORIO, viewModel.estado.value.errorConservacion)

        viewModel.cambiarTitulo("Super Nintendo")
        viewModel.cambiarTipo(TipoProducto.CONSOLA)
        viewModel.cambiarPlataforma(2)
        viewModel.cambiarConservacion(EstadoConservacion.MUY_BUENO)
        viewModel.guardar()
        esperarA { viewModel.estado.value.guardado }

        assertTrue(entorno.peticiones.any { it.method == HttpMethod.Post && it.url.encodedPath == "/api/usuarios/me/biblioteca" })
    }
}
