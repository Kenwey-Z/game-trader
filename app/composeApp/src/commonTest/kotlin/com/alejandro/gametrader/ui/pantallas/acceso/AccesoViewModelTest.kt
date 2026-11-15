package com.alejandro.gametrader.ui.pantallas.acceso

import com.alejandro.gametrader.AUTH_JSON
import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.UsuarioRepository
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_credenciales
import com.alejandro.gametrader.recursos.error_email_repetido
import com.alejandro.gametrader.recursos.error_sin_conexion
import com.alejandro.gametrader.ui.componentes.Mensaje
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Pruebas de los ViewModels de login y registro contra una API falsa
@OptIn(ExperimentalCoroutinesApi::class)
class AccesoViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private fun TestScope.entorno(estado: HttpStatusCode, cuerpo: String) =
        EntornoPrueba(backgroundScope) { json(cuerpo, estado) }

    @Test
    fun `el login con campos vacios muestra los errores y no llama a la API`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entorno(HttpStatusCode.OK, AUTH_JSON)
        val viewModel = LoginViewModel(entorno.sesion, entorno.preferencias)

        viewModel.entrar()

        assertEquals(ErrorCampo.OBLIGATORIO, viewModel.estado.value.errorEmail)
        assertEquals(ErrorCampo.OBLIGATORIO, viewModel.estado.value.errorContrasena)
        assertTrue(entorno.peticiones.isEmpty())
    }

    @Test
    fun `el login correcto guarda el token y la sesion queda iniciada`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entorno(HttpStatusCode.OK, AUTH_JSON)
        val viewModel = LoginViewModel(entorno.sesion, entorno.preferencias)

        viewModel.cambiarEmail("laura@test.com")
        viewModel.cambiarContrasena("1234")
        viewModel.entrar()
        esperarA { entorno.sesion.estado.value is EstadoSesion.Iniciada }

        assertEquals("token-de-prueba", entorno.preferencias.actuales.token)
        val sesion = assertIs<EstadoSesion.Iniciada>(entorno.sesion.estado.value)
        assertEquals("Laura Pérez", sesion.usuario.nombre)
        assertNull(viewModel.estado.value.error)
    }

    @Test
    fun `un login incorrecto muestra el mensaje de credenciales`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entorno(HttpStatusCode.Unauthorized, """{"estado":401,"mensaje":"Email o contraseña incorrectos"}""")
        val viewModel = LoginViewModel(entorno.sesion, entorno.preferencias)

        viewModel.cambiarEmail("laura@test.com")
        viewModel.cambiarContrasena("mala")
        viewModel.entrar()
        esperarA { viewModel.estado.value.error != null && !viewModel.estado.value.enviando }

        assertEquals(Mensaje.DeRecursos(Res.string.error_credenciales), viewModel.estado.value.error)
        assertIs<EstadoSesion.SinSesion>(entorno.sesion.estado.value)
        assertEquals(false, viewModel.estado.value.enviando)
    }

    @Test
    fun `sin internet el login lo dice`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope, hayInternet = false) { throw IllegalStateException("sin red") }
        val viewModel = LoginViewModel(entorno.sesion, entorno.preferencias)

        viewModel.cambiarEmail("laura@test.com")
        viewModel.cambiarContrasena("1234")
        viewModel.entrar()
        esperarA { viewModel.estado.value.error != null && !viewModel.estado.value.enviando }

        assertEquals(Mensaje.DeRecursos(Res.string.error_sin_conexion), viewModel.estado.value.error)
    }

    @Test
    fun `el registro valida todos los campos a la vez`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entorno(HttpStatusCode.Created, AUTH_JSON)
        val viewModel = RegistroViewModel(entorno.sesion, UsuarioRepository(entorno.api, entorno.preferencias))

        viewModel.cambiarEmail("no-es-un-email")
        viewModel.cambiarContrasena("123")
        viewModel.cambiarRepetirContrasena("124")
        viewModel.registrarse()

        val estado = viewModel.estado.value
        assertEquals(ErrorCampo.OBLIGATORIO, estado.errorNombre)
        assertEquals(ErrorCampo.EMAIL_NO_VALIDO, estado.errorEmail)
        assertEquals(ErrorCampo.CONTRASENA_CORTA, estado.errorContrasena)
        assertEquals(ErrorCampo.CONTRASENAS_DISTINTAS, estado.errorRepetir)
        assertTrue(entorno.peticiones.isEmpty())
    }

    @Test
    fun `un email repetido en el registro muestra su mensaje`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entorno(HttpStatusCode.Conflict, """{"estado":409,"mensaje":"Ya existe una cuenta con ese email"}""")
        val viewModel = RegistroViewModel(entorno.sesion, UsuarioRepository(entorno.api, entorno.preferencias))

        viewModel.cambiarNombre("Laura")
        viewModel.cambiarNombreUsuario("laura")
        viewModel.cambiarEmail("laura@test.com")
        viewModel.cambiarContrasena("retro2026")
        viewModel.cambiarRepetirContrasena("retro2026")
        viewModel.registrarse()
        esperarA { viewModel.estado.value.error != null && !viewModel.estado.value.enviando }

        assertEquals(Mensaje.DeRecursos(Res.string.error_email_repetido), viewModel.estado.value.error)
    }

    @Test
    fun `al registrarse se pasa a la pantalla del codigo sin iniciar sesion`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entorno(HttpStatusCode.Created, """{"email":"laura@test.com"}""")
        val viewModel = RegistroViewModel(entorno.sesion, UsuarioRepository(entorno.api, entorno.preferencias))

        viewModel.cambiarNombre("Laura")
        viewModel.cambiarNombreUsuario("laura")
        viewModel.cambiarEmail("Laura@test.com")
        viewModel.cambiarContrasena("retro2026")
        viewModel.cambiarRepetirContrasena("retro2026")
        viewModel.registrarse()
        esperarA { viewModel.estado.value.emailPorConfirmar != null }

        assertEquals("laura@test.com", viewModel.estado.value.emailPorConfirmar)
        assertNull(entorno.preferencias.actuales.token)
    }

    @Test
    fun `entrar con una cuenta sin confirmar lleva a la pantalla del codigo`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entorno(
            HttpStatusCode.Forbidden,
            """{"estado":403,"mensaje":"Confirma tu email para entrar","errores":{"cuenta":"sin_confirmar"}}""",
        )
        val viewModel = LoginViewModel(entorno.sesion, entorno.preferencias)

        viewModel.cambiarEmail("laura@test.com")
        viewModel.cambiarContrasena("retro2026")
        viewModel.entrar()
        esperarA { viewModel.estado.value.emailPorConfirmar != null }

        assertNull(viewModel.estado.value.error)
    }

    @Test
    fun `el nombre de usuario se escribe en minusculas y avisa si esta cogido`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json("""{"disponible":false}""") }
        val viewModel = RegistroViewModel(entorno.sesion, UsuarioRepository(entorno.api, entorno.preferencias))

        viewModel.cambiarNombreUsuario("Laura")
        esperarA { viewModel.estado.value.nombreUsuarioLibre != null }

        assertEquals("laura", viewModel.estado.value.nombreUsuario)
        assertEquals(ErrorCampo.NOMBRE_USUARIO_OCUPADO, viewModel.estado.value.errorNombreUsuario)
    }

    @Test
    fun `si la API dice que el nombre de usuario esta cogido se pone debajo de su campo`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = entorno(
            HttpStatusCode.Conflict,
            """{"estado":409,"mensaje":"Cogido","errores":{"nombreUsuario":"ocupado"}}""",
        )
        val viewModel = RegistroViewModel(entorno.sesion, UsuarioRepository(entorno.api, entorno.preferencias))

        viewModel.cambiarNombre("Laura")
        viewModel.cambiarNombreUsuario("laura")
        viewModel.cambiarEmail("laura@test.com")
        viewModel.cambiarContrasena("retro2026")
        viewModel.cambiarRepetirContrasena("retro2026")
        viewModel.registrarse()
        esperarA { viewModel.estado.value.errorNombreUsuario != null && !viewModel.estado.value.enviando }

        assertEquals(ErrorCampo.NOMBRE_USUARIO_OCUPADO, viewModel.estado.value.errorNombreUsuario)
        assertNull(viewModel.estado.value.error)
    }
}
