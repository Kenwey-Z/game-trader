package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.CambioContrasenaRequest
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.PeticionDesbloqueoRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import com.alejandro.gametrader.api.security.JwtService
import com.alejandro.gametrader.api.security.LimiteIntentosLogin
import com.alejandro.gametrader.api.security.TokenLeido
import com.alejandro.gametrader.api.security.revocadoPara
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.time.Instant
import java.util.Optional
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

// Cambio de contraseña: hay que saber la actual, y al cambiarla los tokens anteriores dejan de valer
class AuthServiceTest {

    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val codificador = BCryptPasswordEncoder(4)
    private val jwt = JwtService("una-clave-de-pruebas-con-al-menos-32-caracteres", 72)
    private val correo = mock(CorreoService::class.java)
    private val peticiones = mock(PeticionDesbloqueoRepository::class.java)
    private val servicio = AuthService(usuarioRepository, codificador, jwt, LimiteIntentosLogin(), correo, peticiones)

    private val usuario = Usuario(nombre = "Laura", nombreUsuario = "laura", email = "laura@test.com", contrasenaHash = codificador.encode("antigua123"), id = 2)

    @BeforeTest
    fun preparar() {
        `when`(usuarioRepository.findById(2)).thenReturn(Optional.of(usuario))
    }

    @Test
    fun `con la contrasena actual correcta se cambia y se devuelve un token nuevo`() {
        val respuesta = servicio.cambiarContrasena(2, CambioContrasenaRequest("antigua123", "nueva4567"))

        assertTrue(codificador.matches("nueva4567", usuario.contrasenaHash))
        assertNotNull(jwt.leer(respuesta.token))
    }

    @Test
    fun `al cambiarla, los tokens de antes dejan de valer y el nuevo si vale`() {
        val antes = Instant.now().minusSeconds(60)

        val respuestaNueva = servicio.cambiarContrasena(2, CambioContrasenaRequest("antigua123", "nueva4567"))

        assertTrue(TokenLeido(2, antes).revocadoPara(usuario))
        assertFalse(jwt.leer(respuestaNueva.token)!!.revocadoPara(usuario))
    }

    @Test
    fun `si la contrasena actual no es correcta no se cambia`() {
        val error = assertFailsWith<ApiException> {
            servicio.cambiarContrasena(2, CambioContrasenaRequest("otra1234", "nueva4567"))
        }

        assertEquals(HttpStatus.BAD_REQUEST, error.estado)
        assertEquals("La contraseña actual no es correcta", error.errores["contrasenaActual"])
        assertFalse(codificador.matches("nueva4567", usuario.contrasenaHash))
    }
}
