package com.alejandro.gametrader.ui.pantallas.biblioteca

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.datos.OfertaRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.recursos.Res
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

// Pruebas de la biblioteca: perfil público (carga, valorar y ofertar, también con el interruptor
// desactivado) y el formulario para añadir un objeto
@OptIn(ExperimentalCoroutinesApi::class)
class BibliotecaViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private val elementoJson = """
        {"id":1,"titulo":"Super Nintendo","tipo":"CONSOLA","plataformaId":2,"plataforma":"Super Nintendo",
         "conservacion":"MUY_BUENO","incluyeCaja":true,"incluyeManual":true,"fechaAlta":"2026-09-01T10:00:00",
         "propietario":{"id":2,"nombre":"Laura"},"propietarioAceptaOfertas":true}
    """.trimIndent()

    private fun perfilJson(media: String) =
        """{"id":2,"nombre":"Laura","ciudad":"A Coruña","objetosBiblioteca":1,"valoracionMedia":$media,"numeroValoraciones":2,"aceptaOfertasBiblioteca":true}"""

    private val ofertaJson = """
        {"id":9,"origen":"BIBLIOTECA","elementoBibliotecaId":1,"titulo":"Super Nintendo","importe":80.0,"estado":"PENDIENTE",
         "fecha":"2026-11-10T21:00:00","comprador":{"id":3,"nombre":"Marcos"},"vendedor":{"id":2,"nombre":"Laura"}}
    """.trimIndent()

    // API falsa para el perfil público de Laura. Tras valorar, la media pasa de 4,5 a 4,0.
    // Si [noAcepta] es true, las ofertas sobre su biblioteca se rechazan como hace la API real
    private fun TestScope.crearPerfil(noAcepta: Boolean = false): Pair<EntornoPrueba, PerfilPublicoViewModel> {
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
        val viewModel = PerfilPublicoViewModel(2, BibliotecaRepository(entorno.api), OfertaRepository(entorno.api), entorno.sesion)
        return entorno to viewModel
    }

    private fun PerfilPublicoViewModel.datos() = (estado.value.datos as EstadoCarga.Contenido).datos

    @Test
    fun `el perfil publico carga los datos con la biblioteca los anuncios y las valoraciones`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crearPerfil()
        esperarA { viewModel.estado.value.datos is EstadoCarga.Contenido }

        assertEquals("Laura", viewModel.datos().perfil.nombre)
        assertEquals(4.5, viewModel.datos().perfil.valoracionMedia)
        assertEquals("Super Nintendo", viewModel.datos().biblioteca.single().titulo)
    }

    @Test
    fun `al valorar se cierra el dialogo y se actualiza la media`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crearPerfil()
        esperarA { viewModel.estado.value.datos is EstadoCarga.Contenido }
        viewModel.abrirValoracion()

        viewModel.valorar(4, "")
        esperarA { (viewModel.estado.value.datos as? EstadoCarga.Contenido)?.datos?.perfil?.valoracionMedia == 4.0 }

        assertEquals(false, viewModel.estado.value.valorando)
    }

    @Test
    fun `una oferta sobre un objeto queda marcada como enviada`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crearPerfil()
        esperarA { viewModel.estado.value.datos is EstadoCarga.Contenido }
        viewModel.abrirOferta(viewModel.datos().biblioteca.single())

        viewModel.ofertar(80.0)
        esperarA { 1L in viewModel.estado.value.ofertasEnviadas }

        assertNull(viewModel.estado.value.ofertandoA)
    }

    @Test
    fun `si el dueno ha desactivado las ofertas se muestra su mensaje traducido`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crearPerfil(noAcepta = true)
        esperarA { viewModel.estado.value.datos is EstadoCarga.Contenido }
        viewModel.abrirOferta(viewModel.datos().biblioteca.single())

        viewModel.ofertar(80.0)
        esperarA { viewModel.estado.value.errorOferta != null && !viewModel.estado.value.enviandoOferta }

        assertEquals(Mensaje.DeRecursos(Res.string.error_no_acepta_ofertas), viewModel.estado.value.errorOferta)
        assertTrue(viewModel.estado.value.ofertasEnviadas.isEmpty())
    }

    @Test
    fun `al anadir un objeto se validan los campos y se envia a mi biblioteca`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath == "/api/plataformas") json("""[{"id":2,"nombre":"Super Nintendo","fabricante":"Nintendo"}]""")
            else json(elementoJson, HttpStatusCode.Created)
        }
        val viewModel = ElementoViewModel(null, BibliotecaRepository(entorno.api), AnuncioRepository(entorno.api))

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
