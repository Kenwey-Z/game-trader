package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.AnuncioRequest
import com.alejandro.gametrader.api.dto.LoginRequest
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.model.datosSancion
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.ModeloRepository
import com.alejandro.gametrader.api.repository.JuegoCatalogoRepository
import com.alejandro.gametrader.api.repository.PeticionDesbloqueoRepository
import com.alejandro.gametrader.api.repository.PlataformaRepository
import com.alejandro.gametrader.api.repository.ProductoRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import com.alejandro.gametrader.api.security.JwtService
import com.alejandro.gametrader.api.security.LimiteIntentosLogin
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.Optional
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Sanciones del panel: bloqueo y "sin publicar", permanentes o hasta una fecha, y lo que le llega a la app
class SancionesTest {

    private val ahora = LocalDateTime.of(2026, 11, 17, 12, 0)
    private val codificador = BCryptPasswordEncoder(4)
    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val auth = AuthService(
        usuarioRepository, codificador, JwtService("una-clave-de-pruebas-con-al-menos-32-caracteres", 72),
        LimiteIntentosLogin(), mock(CorreoService::class.java), mock(PeticionDesbloqueoRepository::class.java),
    )
    private val plataformaRepository = mock(PlataformaRepository::class.java)
    private val anuncios = AnuncioService(
        mock(AnuncioRepository::class.java),
        CatalogoService(plataformaRepository, mock(ProductoRepository::class.java), mock(ModeloRepository::class.java), mock(JuegoCatalogoRepository::class.java)),
        usuarioRepository, mock(AlmacenFotos::class.java), mock(AvisoService::class.java),
    )

    private fun marcos() = Usuario(
        nombre = "Marcos", nombreUsuario = "marcos", email = "marcos@test.com", contrasenaHash = codificador.encode("clave1234"), id = 3,
    ).also {
        `when`(usuarioRepository.findByEmailIgnoreCase("marcos@test.com")).thenReturn(it)
        `when`(usuarioRepository.findById(3)).thenReturn(Optional.of(it))
    }

    @Test
    fun `una sancion temporal se acaba sola al pasar su fecha y una sin fecha no`() {
        val usuario = marcos().apply {
            bloqueado = true
            bloqueadoHasta = ahora.plusHours(2)
            sinPublicar = true
        }

        assertTrue(usuario.estaBloqueado(ahora))
        assertFalse(usuario.estaBloqueado(ahora.plusHours(2)))
        assertFalse(usuario.puedePublicar(ahora.plusYears(10)))
        usuario.sinPublicarHasta = ahora.plusDays(1)
        assertTrue(usuario.puedePublicar(ahora.plusDays(1)))
    }

    @Test
    fun `la app recibe el motivo y los segundos que faltan`() {
        val datos = datosSancion("Spam en el chat", ahora.plusMinutes(90), ahora)

        assertEquals("Spam en el chat", datos["motivo"])
        assertEquals("5400", datos["segundos"])
        assertEquals("2026-11-17T13:30", datos["hasta"])
        // Sin fecha, la sanción es indefinida: no hay cuenta atrás
        assertNull(datosSancion(null, null, ahora)["segundos"])
    }

    @Test
    fun `al entrar bloqueado temporalmente se le dice por que y cuanto falta`() {
        marcos().apply {
            bloqueado = true
            bloqueadoHasta = LocalDateTime.now().plusDays(3)
            motivoBloqueo = "Estafa en una venta"
        }

        val error = assertFailsWith<ApiException> { auth.login(LoginRequest("marcos@test.com", "clave1234")) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
        assertEquals("bloqueada", error.errores["cuenta"])
        assertEquals("Estafa en una venta", error.errores["motivo"])
        assertTrue(error.errores["segundos"]!!.toLong() > 3 * 24 * 3600 - 60)
    }

    @Test
    fun `cuando el bloqueo temporal ha pasado puede entrar sin que nadie lo quite`() {
        marcos().apply {
            bloqueado = true
            bloqueadoHasta = LocalDateTime.now().minusMinutes(1)
        }

        assertNotNull(auth.login(LoginRequest("marcos@test.com", "clave1234")).token)
    }

    @Test
    fun `sin publicar no puede crear anuncios pero si ve el motivo en su perfil`() {
        val usuario = marcos().apply {
            sinPublicar = true
            sinPublicarHasta = LocalDateTime.now().plusDays(7)
            motivoSinPublicar = "Anuncios repetidos"
        }
        val peticion = AnuncioRequest(
            titulo = "Tetris", tipo = TipoProducto.JUEGO, plataformaId = 1, precio = BigDecimal("10.00"),
            conservacion = EstadoConservacion.BUENO,
        )

        val error = assertFailsWith<ApiException> { anuncios.crear(3, peticion) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
        assertEquals("sancion", error.errores["publicar"])
        assertEquals("Anuncios repetidos", error.errores["motivo"])
        val perfil = usuario.toResponse()
        assertTrue(perfil.sinPublicar)
        assertEquals("Anuncios repetidos", perfil.motivoSinPublicar)
        assertTrue(perfil.sinPublicarSegundos!! > 0)
    }

    @Test
    fun `sin sancion el perfil no lleva nada de sanciones`() {
        val perfil = marcos().apply { motivoSinPublicar = "De una sanción ya pasada"; sinPublicarHasta = LocalDateTime.now().minusDays(1); sinPublicar = true }
            .toResponse()

        assertFalse(perfil.sinPublicar)
        assertNull(perfil.motivoSinPublicar)
        assertNull(perfil.sinPublicarSegundos)
    }
}
