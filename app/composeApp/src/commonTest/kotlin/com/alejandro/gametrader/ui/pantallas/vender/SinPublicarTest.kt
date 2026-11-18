package com.alejandro.gametrader.ui.pantallas.vender

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.Sancion
import com.alejandro.gametrader.modelo.TipoProducto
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
import kotlin.test.assertNull

// El administrador no le deja publicar: se ve al abrir el formulario y si llega al publicar
@OptIn(ExperimentalCoroutinesApi::class)
class SinPublicarTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    @Test
    fun `al abrir el formulario se ve el motivo y lo que falta`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            when (peticion.url.encodedPath) {
                "/api/usuarios/me" -> json("""{"id":3,"nombre":"Marcos","email":"m@test.com","sinPublicar":true,"motivoSinPublicar":"Spam","sinPublicarSegundos":3600}""")
                else -> json("[]")
            }
        }
        val viewModel = VenderViewModel(null, AnuncioRepository(entorno.api), BibliotecaRepository(entorno.api), CatalogoRepository(entorno.api))

        esperarA { viewModel.estado.value.sinPublicar != null }
        assertEquals(Sancion("Spam", 3600), viewModel.estado.value.sinPublicar)

        viewModel.sinPublicarTerminado()
        assertNull(viewModel.estado.value.sinPublicar)
    }

    @Test
    fun `si se la quitan mientras rellena al publicar se ve la sancion y no un error`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            when (peticion.url.encodedPath) {
                "/api/plataformas" -> json("""[{"id":1,"nombre":"NES","fabricante":"Nintendo"}]""")
                "/api/usuarios/me" -> json("""{"id":3,"nombre":"Marcos","email":"m@test.com"}""")
                else -> json(
                    """{"estado":403,"mensaje":"No puedes publicar","errores":{"publicar":"sancion","motivo":"Spam"}}""",
                    HttpStatusCode.Forbidden,
                )
            }
        }
        val viewModel = VenderViewModel(null, AnuncioRepository(entorno.api), BibliotecaRepository(entorno.api), CatalogoRepository(entorno.api))
        esperarA { entorno.peticiones.any { it.url.encodedPath == "/api/usuarios/me" } }
        assertNull(viewModel.estado.value.sinPublicar)
        viewModel.cambiarTitulo("Tetris")
        viewModel.cambiarTipo(TipoProducto.JUEGO)
        viewModel.cambiarPlataforma(1)
        viewModel.cambiarPrecio("10")
        viewModel.cambiarConservacion(EstadoConservacion.BUENO)

        viewModel.guardar()
        esperarA { viewModel.estado.value.sinPublicar != null && !viewModel.estado.value.enviando }

        // Sin fecha: no hay cuenta atrás
        assertEquals(Sancion("Spam", null), viewModel.estado.value.sinPublicar)
        assertNull(viewModel.estado.value.error)
    }
}
