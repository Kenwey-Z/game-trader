package com.alejandro.gametrader.ui.pantallas.ajustes

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_contrasena_actual
import com.alejandro.gametrader.recursos.error_email_igual
import com.alejandro.gametrader.recursos.error_email_repetido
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

// Cambio de email: se valida antes de enviar, se pasa al código, con el bueno se guarda el email nuevo en el
// móvil y los errores de la API se explican
@OptIn(ExperimentalCoroutinesApi::class)
class CambiarEmailViewModelTest {

    private val usuarioNuevo = """{"id":2,"nombre":"Laura Pérez","email":"nueva@test.com","ciudad":"A Coruña","rol":"USUARIO"}"""

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    @Test
    fun `un email no valido o sin contrasena no se envia`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json("", HttpStatusCode.NoContent) }
        val viewModel = CambiarEmailViewModel(entorno.sesion)

        viewModel.cambiarEmail("no-es-un-email")
        viewModel.pedir()

        assertEquals(ErrorCampo.EMAIL_NO_VALIDO, viewModel.estado.value.errorEmail)
        assertEquals(ErrorCampo.OBLIGATORIO, viewModel.estado.value.errorContrasena)
        assertTrue(entorno.peticiones.isEmpty())
    }

    @Test
    fun `con todo bien pasa al codigo y con el codigo bueno se guarda el email nuevo`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath.endsWith("/confirmar")) json(usuarioNuevo) else json("", HttpStatusCode.NoContent)
        }
        val viewModel = CambiarEmailViewModel(entorno.sesion)

        viewModel.cambiarEmail("nueva@test.com")
        viewModel.cambiarContrasena("clave1234")
        viewModel.pedir()
        esperarA { viewModel.estado.value.paso == PasoCambioEmail.CODIGO }

        viewModel.cambiarCodigo("12a3456")
        assertEquals("123456", viewModel.estado.value.codigo)
        viewModel.confirmar()
        esperarA { viewModel.estado.value.paso == PasoCambioEmail.HECHO }
        // Las preferencias guardadas se ven un instante después: se espera a ellas, no se supone cuándo llegan
        esperarA { entorno.preferencias.actuales.usuario?.email == "nueva@test.com" }

        assertEquals(listOf("/api/auth/email", "/api/auth/email/confirmar"), entorno.peticiones.map { it.url.encodedPath })
        assertEquals("nueva@test.com", entorno.preferencias.actuales.usuario?.email)
        // La contraseña no se queda en el estado
        assertEquals("", viewModel.estado.value.contrasena)
    }

    @Test
    fun `la contrasena mal se explica y no se pasa al codigo`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) {
            json("""{"estado":400,"mensaje":"La contraseña actual no es correcta","errores":{"contrasenaActual":"mal"}}""", HttpStatusCode.BadRequest)
        }
        val viewModel = CambiarEmailViewModel(entorno.sesion)

        viewModel.cambiarEmail("nueva@test.com")
        viewModel.cambiarContrasena("otra1234")
        viewModel.pedir()
        esperarA { viewModel.estado.value.error != null && !viewModel.estado.value.enviando }

        assertEquals(Mensaje.DeRecursos(Res.string.error_contrasena_actual), viewModel.estado.value.error)
        assertEquals(PasoCambioEmail.PEDIR, viewModel.estado.value.paso)
    }

    @Test
    fun `el mismo email o uno de otra cuenta se explican`() = runTest(UnconfinedTestDispatcher()) {
        var respuesta = """{"estado":400,"mensaje":"Ese ya es tu email","errores":{"emailNuevo":"igual"}}""" to HttpStatusCode.BadRequest
        val entorno = EntornoPrueba(backgroundScope) { json(respuesta.first, respuesta.second) }
        val viewModel = CambiarEmailViewModel(entorno.sesion)
        viewModel.cambiarEmail("laura@test.com")
        viewModel.cambiarContrasena("clave1234")

        viewModel.pedir()
        esperarA { viewModel.estado.value.error != null && !viewModel.estado.value.enviando }
        assertEquals(Mensaje.DeRecursos(Res.string.error_email_igual), viewModel.estado.value.error)

        respuesta = """{"estado":409,"mensaje":"Ya existe","errores":{"emailNuevo":"repetido"}}""" to HttpStatusCode.Conflict
        viewModel.cambiarEmail("marcos@test.com")
        viewModel.pedir()
        esperarA { viewModel.estado.value.error != null && !viewModel.estado.value.enviando }
        assertEquals(Mensaje.DeRecursos(Res.string.error_email_repetido), viewModel.estado.value.error)
    }
}
