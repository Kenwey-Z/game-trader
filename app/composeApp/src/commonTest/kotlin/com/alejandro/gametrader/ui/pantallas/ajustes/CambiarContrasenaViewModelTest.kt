package com.alejandro.gametrader.ui.pantallas.ajustes

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.USUARIO_JSON
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_contrasena_actual
import com.alejandro.gametrader.ui.componentes.Mensaje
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

// Pruebas del cambio de contraseña: validación antes de enviar, token nuevo y contraseña actual incorrecta
@OptIn(ExperimentalCoroutinesApi::class)
class CambiarContrasenaViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private fun CambiarContrasenaViewModel.escribir(actual: String, nueva: String, repetir: String) {
        cambiarActual(actual)
        cambiarNueva(nueva)
        cambiarRepetir(repetir)
    }

    @Test
    fun `si la nueva no cumple las reglas o no coincide no se llama a la API`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json("""{"token":"nuevo","usuario":$USUARIO_JSON}""") }
        val viewModel = CambiarContrasenaViewModel(entorno.sesion)

        viewModel.escribir("", "corta", "otra")
        viewModel.guardar()

        assertEquals(ErrorCampo.OBLIGATORIO, viewModel.estado.value.errorActual)
        assertEquals(ErrorCampo.CONTRASENA_CORTA, viewModel.estado.value.errorNueva)
        assertEquals(ErrorCampo.CONTRASENAS_DISTINTAS, viewModel.estado.value.errorRepetir)
        assertTrue(entorno.peticiones.isEmpty())
    }

    @Test
    fun `al cambiarla se guarda el token nuevo y se vacian los campos`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json("""{"token":"nuevo","usuario":$USUARIO_JSON}""") }
        val viewModel = CambiarContrasenaViewModel(entorno.sesion)

        viewModel.escribir("antigua123", "nueva4567", "nueva4567")
        viewModel.guardar()
        esperarA { viewModel.estado.value.cambiada }
        // Las preferencias guardadas se ven un instante después: se espera a ellas, no se supone cuándo llegan
        esperarA { entorno.preferencias.actuales.token == "nuevo" }

        assertEquals("nuevo", entorno.preferencias.actuales.token)
        assertEquals("", viewModel.estado.value.nueva)
        val peticion = entorno.peticiones.single()
        assertEquals(HttpMethod.Put, peticion.method)
        assertEquals("/api/auth/contrasena", peticion.url.encodedPath)
    }

    @Test
    fun `si la actual no es correcta se dice y la nueva se queda escrita`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) {
            json("""{"estado":400,"mensaje":"La contraseña actual no es correcta"}""", HttpStatusCode.BadRequest)
        }
        val viewModel = CambiarContrasenaViewModel(entorno.sesion)

        viewModel.escribir("mala1234", "nueva4567", "nueva4567")
        viewModel.guardar()
        esperarA { viewModel.estado.value.error != null && !viewModel.estado.value.enviando }

        assertEquals(Mensaje.DeRecursos(Res.string.error_contrasena_actual), viewModel.estado.value.error)
        assertEquals("nueva4567", viewModel.estado.value.nueva)
    }
}
