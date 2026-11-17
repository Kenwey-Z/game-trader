package com.alejandro.gametrader.ui.pantallas.acceso

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.EstadoPeticion
import com.alejandro.gametrader.modelo.Sancion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_desbloqueo_espera
import com.alejandro.gametrader.ui.componentes.Mensaje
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

// Cuenta bloqueada en el login: se explica cómo va su petición, y desde ahí se pide el desbloqueo
@OptIn(ExperimentalCoroutinesApi::class)
class DesbloqueoViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private fun LoginViewModel.rellenar() {
        cambiarEmail("marcos@test.com")
        cambiarContrasena("clave1234")
    }

    @Test
    fun `al entrar con la cuenta bloqueada se ve la peticion rechazada y su respuesta`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) {
            json(
                """{"estado":403,"mensaje":"Bloqueada","errores":{"cuenta":"bloqueada","peticion":"RECHAZADA","respuesta":"Vendías copias"}}""",
                HttpStatusCode.Forbidden,
            )
        }
        val viewModel = LoginViewModel(entorno.sesion, entorno.preferencias)
        viewModel.rellenar()

        viewModel.entrar()
        esperarA { viewModel.estado.value.bloqueo != null && !viewModel.estado.value.enviando }

        assertEquals(CuentaBloqueada(EstadoPeticion.RECHAZADA, "Vendías copias"), viewModel.estado.value.bloqueo)
    }

    @Test
    fun `si el bloqueo es temporal se ve el motivo y cuanto falta tambien tras pedir el desbloqueo`() = runTest(UnconfinedTestDispatcher()) {
        var pedido = false
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath.endsWith("/desbloqueo")) {
                pedido = true
                json("", HttpStatusCode.NoContent)
            } else {
                json(
                    """{"estado":403,"mensaje":"Bloqueada","errores":{"cuenta":"bloqueada","motivo":"Estafa","segundos":"7200"}}""",
                    HttpStatusCode.Forbidden,
                )
            }
        }
        val viewModel = LoginViewModel(entorno.sesion, entorno.preferencias)
        viewModel.rellenar()

        viewModel.entrar()
        esperarA { viewModel.estado.value.bloqueo != null && !viewModel.estado.value.enviando }
        assertEquals(Sancion("Estafa", 7200), viewModel.estado.value.bloqueo?.sancion)

        viewModel.abrirDesbloqueo()
        viewModel.cambiarMensajeDesbloqueo("Fue un error")
        viewModel.pedirDesbloqueo()
        esperarA { pedido && viewModel.estado.value.bloqueo?.peticion == EstadoPeticion.PENDIENTE }
        assertEquals(Sancion("Estafa", 7200), viewModel.estado.value.bloqueo?.sancion)
    }

    @Test
    fun `sin mensaje no se envia y con mensaje queda pendiente`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json("", HttpStatusCode.NoContent) }
        val viewModel = LoginViewModel(entorno.sesion, entorno.preferencias)
        viewModel.rellenar()
        viewModel.abrirDesbloqueo()

        viewModel.pedirDesbloqueo()
        assertEquals(ErrorCampo.OBLIGATORIO, viewModel.estado.value.errorMensajeDesbloqueo)
        assertTrue(entorno.peticiones.isEmpty())

        viewModel.cambiarMensajeDesbloqueo("Fue un error")
        viewModel.pedirDesbloqueo()
        esperarA { viewModel.estado.value.bloqueo?.peticion == EstadoPeticion.PENDIENTE }

        assertEquals("/api/auth/desbloqueo", entorno.peticiones.single().url.encodedPath)
        assertEquals(false, viewModel.estado.value.pidiendoDesbloqueo)
    }

    @Test
    fun `si ya lo pidio hoy se explica que espere`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) {
            json("""{"estado":429,"mensaje":"Espera","errores":{"peticion":"espera"}}""", HttpStatusCode.TooManyRequests)
        }
        val viewModel = LoginViewModel(entorno.sesion, entorno.preferencias)
        viewModel.rellenar()
        viewModel.abrirDesbloqueo()
        viewModel.cambiarMensajeDesbloqueo("Otra vez")

        viewModel.pedirDesbloqueo()
        esperarA { viewModel.estado.value.errorDesbloqueo != null && !viewModel.estado.value.enviandoDesbloqueo }

        assertEquals(Mensaje.DeRecursos(Res.string.error_desbloqueo_espera), viewModel.estado.value.errorDesbloqueo)
    }
}
