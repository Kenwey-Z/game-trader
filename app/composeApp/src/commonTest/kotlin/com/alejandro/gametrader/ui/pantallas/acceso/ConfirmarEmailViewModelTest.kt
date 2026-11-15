package com.alejandro.gametrader.ui.pantallas.acceso

import com.alejandro.gametrader.AUTH_JSON
import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_codigo_caducado
import com.alejandro.gametrader.recursos.error_codigo_espera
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
import kotlin.test.assertIs
import kotlin.test.assertTrue

// Pantalla del código del email: solo admite 6 cifras, con el bueno empieza la sesión y los errores se explican
@OptIn(ExperimentalCoroutinesApi::class)
class ConfirmarEmailViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    @Test
    fun `el codigo solo admite cifras y como mucho 6, y uno corto no se envia`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json(AUTH_JSON) }
        val viewModel = ConfirmarEmailViewModel("laura@test.com", entorno.sesion)

        viewModel.cambiarCodigo("12a34567")
        assertEquals("123456", viewModel.estado.value.codigo)

        viewModel.cambiarCodigo("123")
        viewModel.confirmar()
        assertEquals(ErrorCampo.CODIGO_NO_VALIDO, viewModel.estado.value.errorCodigo)
        assertTrue(entorno.peticiones.isEmpty())
    }

    @Test
    fun `con el codigo bueno empieza la sesion`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json(AUTH_JSON) }
        val viewModel = ConfirmarEmailViewModel("laura@test.com", entorno.sesion)

        viewModel.cambiarCodigo("123456")
        viewModel.confirmar()
        esperarA { entorno.sesion.estado.value is EstadoSesion.Iniciada }

        assertIs<EstadoSesion.Iniciada>(entorno.sesion.estado.value)
        assertEquals("/api/auth/confirmar", entorno.peticiones.single().url.encodedPath)
    }

    @Test
    fun `un codigo caducado se explica`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) {
            json("""{"estado":400,"mensaje":"El código ha caducado","errores":{"codigo":"caducado"}}""", HttpStatusCode.BadRequest)
        }
        val viewModel = ConfirmarEmailViewModel("laura@test.com", entorno.sesion)

        viewModel.cambiarCodigo("123456")
        viewModel.confirmar()
        esperarA { viewModel.estado.value.error != null && !viewModel.estado.value.enviando }

        assertEquals(Mensaje.DeRecursos(Res.string.error_codigo_caducado), viewModel.estado.value.error)
    }

    @Test
    fun `pedir otro codigo antes de un minuto avisa de que hay que esperar`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) {
            json("""{"estado":429,"mensaje":"Espera un minuto"}""", HttpStatusCode.TooManyRequests)
        }
        val viewModel = ConfirmarEmailViewModel("laura@test.com", entorno.sesion)

        viewModel.reenviar()
        esperarA { viewModel.estado.value.error != null && !viewModel.estado.value.reenviando }

        assertEquals(Mensaje.DeRecursos(Res.string.error_codigo_espera), viewModel.estado.value.error)
    }
}
