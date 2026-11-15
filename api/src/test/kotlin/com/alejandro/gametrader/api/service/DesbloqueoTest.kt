package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.DesbloqueoRequest
import com.alejandro.gametrader.api.dto.LoginRequest
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.EstadoPeticion
import com.alejandro.gametrader.api.model.PeticionDesbloqueo
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.PeticionDesbloqueoRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import com.alejandro.gametrader.api.security.JwtService
import com.alejandro.gametrader.api.security.LimiteIntentosLogin
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.anyLong
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

// Peticiones de desbloqueo: solo con la contraseña buena y la cuenta bloqueada, una pendiente como mucho y una al
// día, y el login de una cuenta bloqueada dice cómo va su petición
class DesbloqueoTest {

    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val peticiones = mock(PeticionDesbloqueoRepository::class.java)
    private val correo = mock(CorreoService::class.java)
    private val codificador = BCryptPasswordEncoder(4)
    private val servicio = AuthService(
        usuarioRepository, codificador, JwtService("una-clave-de-pruebas-con-al-menos-32-caracteres", 72), LimiteIntentosLogin(), correo, peticiones,
    )

    private fun marcos(bloqueado: Boolean = true) = Usuario(
        nombre = "Marcos", nombreUsuario = "marcos", email = "marcos@test.com", contrasenaHash = codificador.encode("clave1234"),
        bloqueado = bloqueado, id = 3,
    ).also { `when`(usuarioRepository.findByEmailIgnoreCase("marcos@test.com")).thenReturn(it) }

    private fun ultima(estado: EstadoPeticion, hace: Long = 3, respuesta: String? = null) {
        val peticion = PeticionDesbloqueo(usuario = marcos(), mensaje = "Fue un error", estado = estado, respuesta = respuesta,
            fecha = LocalDateTime.now().minusDays(hace), id = 1)
        `when`(peticiones.findFirstByUsuarioIdOrderByFechaDescIdDesc(3)).thenReturn(peticion)
    }

    @Test
    fun `con la contrasena buena se guarda la peticion y se avisa al soporte`() {
        val usuario = marcos()
        `when`(peticiones.save(cualquiera<PeticionDesbloqueo>())).thenAnswer { (it.arguments[0] as PeticionDesbloqueo).apply { id = 8 } }

        servicio.pedirDesbloqueo(DesbloqueoRequest("marcos@test.com", "clave1234", "  Fue un error  "))

        val guardada = ArgumentCaptor.forClass(PeticionDesbloqueo::class.java)
        verify(peticiones).save(guardada.capture() ?: PeticionDesbloqueo(usuario = usuario, mensaje = ""))
        assertEquals("Fue un error", guardada.value.mensaje)
        assertEquals(EstadoPeticion.PENDIENTE, guardada.value.estado)
        verify(correo).avisarPeticionDesbloqueo(anyLong(), cualquiera(), igual("Fue un error"))
    }

    @Test
    fun `sin la contrasena buena no se guarda nada`() {
        marcos()

        val error = assertFailsWith<ApiException> { servicio.pedirDesbloqueo(DesbloqueoRequest("marcos@test.com", "otra1234", "Hola")) }

        assertEquals(HttpStatus.UNAUTHORIZED, error.estado)
        verify(peticiones, never()).save(cualquiera())
    }

    @Test
    fun `una cuenta que no esta bloqueada no puede pedirlo`() {
        marcos(bloqueado = false)

        val error = assertFailsWith<ApiException> { servicio.pedirDesbloqueo(DesbloqueoRequest("marcos@test.com", "clave1234", "Hola")) }

        assertEquals("no_bloqueada", error.errores["cuenta"])
    }

    @Test
    fun `con una pendiente no se puede pedir otra y tras rechazarla hay que esperar un dia`() {
        ultima(EstadoPeticion.PENDIENTE)
        assertEquals(HttpStatus.CONFLICT, assertFailsWith<ApiException> { servicio.pedirDesbloqueo(DesbloqueoRequest("marcos@test.com", "clave1234", "Otra")) }.estado)

        ultima(EstadoPeticion.RECHAZADA, hace = 0)
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, assertFailsWith<ApiException> { servicio.pedirDesbloqueo(DesbloqueoRequest("marcos@test.com", "clave1234", "Otra")) }.estado)
    }

    @Test
    fun `el login de una cuenta bloqueada dice como va su peticion y la respuesta`() {
        ultima(EstadoPeticion.RECHAZADA, respuesta = "Vendías copias")

        val error = assertFailsWith<ApiException> { servicio.login(LoginRequest("marcos@test.com", "clave1234")) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
        assertEquals("bloqueada", error.errores["cuenta"])
        assertEquals("RECHAZADA", error.errores["peticion"])
        assertEquals("Vendías copias", error.errores["respuesta"])
    }

    @Test
    fun `sin peticiones el login bloqueado no dice nada de ellas`() {
        marcos()

        val error = assertFailsWith<ApiException> { servicio.login(LoginRequest("marcos@test.com", "clave1234")) }

        assertFalse("peticion" in error.errores)
    }
}
