package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.CambioEmailRequest
import com.alejandro.gametrader.api.dto.ConfirmarCambioEmailRequest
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
import java.util.Optional
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

// Cambio de email: hace falta la contraseña, el código llega al email nuevo, la cuenta no cambia hasta
// confirmarlo, al antiguo le llega un aviso y el código caduca y admite pocos fallos
class CambioEmailTest {

    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val codificador = BCryptPasswordEncoder(4)
    private val correo = mock(CorreoService::class.java)
    private val peticiones = mock(PeticionDesbloqueoRepository::class.java)
    private val servicio = AuthService(
        usuarioRepository, codificador, JwtService("una-clave-de-pruebas-con-al-menos-32-caracteres", 72), LimiteIntentosLogin(), correo, peticiones,
    )

    // Laura, con la contraseña clave1234 y, si se pide, un cambio a nueva@test.com con el código 123456
    private fun laura(pendiente: Boolean = false, caduca: LocalDateTime = LocalDateTime.now().plusMinutes(10), intentos: Int = 0) = Usuario(
        nombre = "Laura", nombreUsuario = "laura", email = "laura@test.com", contrasenaHash = codificador.encode("clave1234"), id = 2,
        emailPendiente = if (pendiente) "nueva@test.com" else null,
        codigoConfirmacion = if (pendiente) codificador.encode("123456") else null,
        codigoCaduca = if (pendiente) caduca else null,
        intentosCodigo = intentos,
    ).also { `when`(usuarioRepository.findById(2)).thenReturn(Optional.of(it)) }

    @Test
    fun `al pedirlo el codigo llega al email nuevo y la cuenta sigue con el antiguo`() {
        val usuario = laura()

        servicio.pedirCambioEmail(2, CambioEmailRequest("Nueva@Test.com", "clave1234"))

        assertEquals("laura@test.com", usuario.email)
        assertEquals("nueva@test.com", usuario.emailPendiente)
        val codigo = ArgumentCaptor.forClass(String::class.java)
        verify(correo).enviarCodigoCambioEmail(igual("nueva@test.com"), igual("Laura"), codigo.capture() ?: "", anyLong())
        assert(codigo.value.matches(Regex("[0-9]{6}")))
    }

    @Test
    fun `sin la contrasena buena no se envia nada`() {
        val usuario = laura()

        val error = assertFailsWith<ApiException> { servicio.pedirCambioEmail(2, CambioEmailRequest("nueva@test.com", "otra1234")) }

        assertEquals(HttpStatus.BAD_REQUEST, error.estado)
        assertNull(usuario.emailPendiente)
        verify(correo, never()).enviarCodigoCambioEmail(cualquiera(), cualquiera(), cualquiera(), anyLong())
    }

    @Test
    fun `no se puede usar el email de otra cuenta`() {
        laura()
        `when`(usuarioRepository.existsByEmailIgnoreCase("marcos@test.com")).thenReturn(true)

        val error = assertFailsWith<ApiException> { servicio.pedirCambioEmail(2, CambioEmailRequest("marcos@test.com", "clave1234")) }

        assertEquals(HttpStatus.CONFLICT, error.estado)
        assertEquals("repetido", error.errores["emailNuevo"])
    }

    @Test
    fun `no se puede pedir otro codigo antes de un minuto`() {
        laura(pendiente = true, caduca = LocalDateTime.now().plusMinutes(15).minusSeconds(5))

        val error = assertFailsWith<ApiException> { servicio.pedirCambioEmail(2, CambioEmailRequest("nueva@test.com", "clave1234")) }

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, error.estado)
    }

    @Test
    fun `con el codigo bueno se cambia el email y se avisa al antiguo`() {
        val usuario = laura(pendiente = true)

        val respuesta = servicio.confirmarCambioEmail(2, ConfirmarCambioEmailRequest("123456"))

        assertEquals("nueva@test.com", respuesta.email)
        assertEquals("nueva@test.com", usuario.email)
        assertNull(usuario.emailPendiente)
        assertNull(usuario.codigoConfirmacion)
        verify(correo).avisarCambioEmail("laura@test.com", "Laura", "nueva@test.com")
    }

    @Test
    fun `si el aviso al antiguo no sale el cambio se mantiene`() {
        val usuario = laura(pendiente = true)
        doThrow(MailSendException("sin conexión")).`when`(correo).avisarCambioEmail(cualquiera(), cualquiera(), cualquiera())

        servicio.confirmarCambioEmail(2, ConfirmarCambioEmailRequest("123456"))

        assertEquals("nueva@test.com", usuario.email)
    }

    @Test
    fun `un codigo malo cuenta como fallo y al quinto ya no vale ni el bueno`() {
        val usuario = laura(pendiente = true, intentos = 4)

        assertEquals(HttpStatus.BAD_REQUEST, assertFailsWith<ApiException> { servicio.confirmarCambioEmail(2, ConfirmarCambioEmailRequest("000000")) }.estado)
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, assertFailsWith<ApiException> { servicio.confirmarCambioEmail(2, ConfirmarCambioEmailRequest("123456")) }.estado)
        assertEquals("laura@test.com", usuario.email)
    }

    @Test
    fun `un codigo caducado no cambia nada`() {
        val usuario = laura(pendiente = true, caduca = LocalDateTime.now().minusMinutes(1))

        val error = assertFailsWith<ApiException> { servicio.confirmarCambioEmail(2, ConfirmarCambioEmailRequest("123456")) }

        assertEquals("caducado", error.errores["codigo"])
        assertEquals("laura@test.com", usuario.email)
    }

    @Test
    fun `sin haber pedido el cambio no hay nada que confirmar`() {
        laura()

        val error = assertFailsWith<ApiException> { servicio.confirmarCambioEmail(2, ConfirmarCambioEmailRequest("123456")) }

        assertEquals("sin_cambio", error.errores["codigo"])
    }
}
