package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.ConfirmarEmailRequest
import com.alejandro.gametrader.api.dto.LoginRequest
import com.alejandro.gametrader.api.dto.ReenviarCodigoRequest
import com.alejandro.gametrader.api.dto.RegistroRequest
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.PeticionDesbloqueoRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import com.alejandro.gametrader.api.security.JwtService
import com.alejandro.gametrader.api.security.LimiteIntentosLogin
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.anyLong
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.mail.MailSendException
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Confirmación del email: la cuenta nace sin confirmar, no se entra hasta escribir el código, los fallos se
// cuentan, el código caduca y no se puede pedir otro cada segundo
class ConfirmacionEmailTest {

    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val codificador = BCryptPasswordEncoder(4)
    private val correo = mock(CorreoService::class.java)
    private val peticiones = mock(PeticionDesbloqueoRepository::class.java)
    private val servicio = AuthService(
        usuarioRepository, codificador, JwtService("una-clave-de-pruebas-con-al-menos-32-caracteres", 72), LimiteIntentosLogin(), correo, peticiones,
    )

    // Usuario sin confirmar con el código 123456, que caduca dentro de 10 minutos
    private fun sinConfirmar(caduca: LocalDateTime = LocalDateTime.now().plusMinutes(10), intentos: Int = 0) = Usuario(
        nombre = "Laura", nombreUsuario = "laura", email = "laura@test.com", contrasenaHash = codificador.encode("clave1234"), emailConfirmado = false,
        codigoConfirmacion = codificador.encode("123456"), codigoCaduca = caduca, intentosCodigo = intentos, id = 2,
    ).also { `when`(usuarioRepository.findByEmailIgnoreCase("laura@test.com")).thenReturn(it) }

    @Test
    fun `al registrarse la cuenta queda sin confirmar y le llega un codigo de 6 cifras`() {
        `when`(usuarioRepository.save(cualquiera<Usuario>())).thenAnswer { (it.arguments[0] as Usuario).apply { id = 9 } }

        val respuesta = servicio.registrar(RegistroRequest(nombre = "Laura", nombreUsuario = "laura", email = "Laura@Test.com", contrasena = "clave1234"))

        assertEquals("laura@test.com", respuesta.email)
        val codigo = ArgumentCaptor.forClass(String::class.java)
        verify(correo).enviarCodigo(igual("laura@test.com"), igual("Laura"), codigo.capture() ?: "", anyLong())
        assertTrue(codigo.value.matches(Regex("[0-9]{6}")))
    }

    @Test
    fun `sin confirmar no se puede entrar aunque la contrasena sea buena`() {
        sinConfirmar()

        val error = assertFailsWith<ApiException> { servicio.login(LoginRequest("laura@test.com", "clave1234")) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
        assertEquals("sin_confirmar", error.errores["cuenta"])
    }

    @Test
    fun `con el codigo bueno se confirma y se entra`() {
        val usuario = sinConfirmar()

        val respuesta = servicio.confirmarEmail(ConfirmarEmailRequest("laura@test.com", "123456"))

        assertNotNull(respuesta.token)
        assertTrue(usuario.emailConfirmado)
        assertNull(usuario.codigoConfirmacion)
    }

    @Test
    fun `un codigo malo cuenta como fallo y al quinto hay que pedir otro`() {
        val usuario = sinConfirmar(intentos = 4)

        assertEquals(HttpStatus.BAD_REQUEST, assertFailsWith<ApiException> { servicio.confirmarEmail(ConfirmarEmailRequest("laura@test.com", "000000")) }.estado)
        assertEquals(5, usuario.intentosCodigo)
        // Ya ni siquiera el bueno vale
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, assertFailsWith<ApiException> { servicio.confirmarEmail(ConfirmarEmailRequest("laura@test.com", "123456")) }.estado)
        assertFalse(usuario.emailConfirmado)
    }

    @Test
    fun `un codigo caducado no vale`() {
        sinConfirmar(caduca = LocalDateTime.now().minusMinutes(1))

        val error = assertFailsWith<ApiException> { servicio.confirmarEmail(ConfirmarEmailRequest("laura@test.com", "123456")) }

        assertEquals("caducado", error.errores["codigo"])
    }

    @Test
    fun `no se puede pedir otro codigo antes de un minuto`() {
        // Enviado hace unos segundos: caduca dentro de casi 15 minutos
        sinConfirmar(caduca = LocalDateTime.now().plusMinutes(15).minusSeconds(5))

        val error = assertFailsWith<ApiException> { servicio.reenviarCodigo(ReenviarCodigoRequest("laura@test.com")) }

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, error.estado)
    }

    @Test
    fun `pedir un codigo para un email que no existe no envia nada ni da pistas`() {
        servicio.reenviarCodigo(ReenviarCodigoRequest("nadie@test.com"))

        verify(correo, never()).enviarCodigo(cualquiera(), cualquiera(), cualquiera(), anyLong())
    }

    @Test
    fun `si el correo no se puede enviar se avisa con un 503`() {
        `when`(usuarioRepository.save(cualquiera<Usuario>())).thenAnswer { it.arguments[0] }
        doThrow(MailSendException("sin conexión")).`when`(correo).enviarCodigo(cualquiera(), cualquiera(), cualquiera(), anyLong())

        val error = assertFailsWith<ApiException> { servicio.registrar(RegistroRequest(nombre = "Laura", nombreUsuario = "laura", email = "laura@test.com", contrasena = "clave1234")) }

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.estado)
    }

    @Test
    fun `registrarse otra vez con una cuenta sin confirmar la rehace en vez de dar error`() {
        // El primer intento se cortó: la cuenta existe sin confirmar y el código se envió hace 5 minutos
        val usuario = sinConfirmar(caduca = LocalDateTime.now().plusMinutes(10))

        val respuesta = servicio.registrar(RegistroRequest(nombre = "Laura P", nombreUsuario = "laura", email = "laura@test.com", contrasena = "nueva1234"))

        assertEquals("laura@test.com", respuesta.email)
        assertEquals("Laura P", usuario.nombre)
        assertTrue(codificador.matches("nueva1234", usuario.contrasenaHash))
        verify(correo).enviarCodigo(igual("laura@test.com"), igual("Laura P"), cualquiera(), anyLong())
    }

    @Test
    fun `si el codigo se acaba de enviar no se envia otro al repetir el registro`() {
        sinConfirmar(caduca = LocalDateTime.now().plusMinutes(15).minusSeconds(5))

        servicio.registrar(RegistroRequest(nombre = "Laura", nombreUsuario = "laura", email = "laura@test.com", contrasena = "clave1234"))

        verify(correo, never()).enviarCodigo(cualquiera(), cualquiera(), cualquiera(), anyLong())
    }

    @Test
    fun `con una cuenta confirmada el email sigue estando repetido`() {
        `when`(usuarioRepository.findByEmailIgnoreCase("laura@test.com")).thenReturn(LAURA)

        val error = assertFailsWith<ApiException> {
            servicio.registrar(RegistroRequest(nombre = "Laura", nombreUsuario = "otra", email = "laura@test.com", contrasena = "clave1234"))
        }

        assertEquals("repetido", error.errores["email"])
    }

    @Test
    fun `no se puede registrar un nombre de usuario cogido, aunque cambien las mayusculas`() {
        `when`(usuarioRepository.existsByNombreUsuarioIgnoreCase("laura")).thenReturn(true)

        val error = assertFailsWith<ApiException> {
            servicio.registrar(RegistroRequest(nombre = "Laura", nombreUsuario = "Laura", email = "otra@test.com", contrasena = "clave1234"))
        }

        assertEquals(HttpStatus.CONFLICT, error.estado)
        assertEquals("ocupado", error.errores["nombreUsuario"])
    }

    @Test
    fun `el nombre de usuario se guarda en minusculas`() {
        `when`(usuarioRepository.save(cualquiera<Usuario>())).thenAnswer { it.arguments[0] }
        val guardado = ArgumentCaptor.forClass(Usuario::class.java)

        servicio.registrar(RegistroRequest(nombre = "Laura", nombreUsuario = " Laura_P ", email = "laura@test.com", contrasena = "clave1234"))

        verify(usuarioRepository).save(guardado.capture() ?: Usuario(nombre = "", nombreUsuario = "", email = "", contrasenaHash = ""))
        assertEquals("laura_p", guardado.value.nombreUsuario)
    }
}
