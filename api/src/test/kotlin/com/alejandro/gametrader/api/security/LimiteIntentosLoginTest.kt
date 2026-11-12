package com.alejandro.gametrader.api.security

import com.alejandro.gametrader.api.exception.ApiException
import org.springframework.http.HttpStatus
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Límite de intentos de login: bloquea un email tras 5 fallos seguidos durante 15 minutos
class LimiteIntentosLoginTest {

    private val inicio = Instant.parse("2026-11-12T10:00:00Z")
    private val limite = LimiteIntentosLogin().apply { reloj = Clock.fixed(inicio, ZoneOffset.UTC) }

    private fun fallar(veces: Int, email: String = "laura@test.com") = repeat(veces) { limite.registrarFallo(email) }

    @Test
    fun `con menos de 5 fallos se puede seguir intentando`() {
        fallar(MAXIMO_INTENTOS_LOGIN - 1)

        limite.comprobar("laura@test.com")
    }

    @Test
    fun `al quinto fallo el email queda bloqueado con un 429`() {
        fallar(MAXIMO_INTENTOS_LOGIN)

        val error = assertFailsWith<ApiException> { limite.comprobar("laura@test.com") }

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, error.estado)
    }

    @Test
    fun `el bloqueo no distingue mayusculas ni espacios en el email`() {
        fallar(MAXIMO_INTENTOS_LOGIN, " Laura@Test.com ")

        assertFailsWith<ApiException> { limite.comprobar("laura@test.com") }
    }

    @Test
    fun `pasados 15 minutos se puede volver a intentar`() {
        fallar(MAXIMO_INTENTOS_LOGIN)

        limite.reloj = Clock.fixed(inicio.plus(DURACION_BLOQUEO_LOGIN).plusSeconds(1), ZoneOffset.UTC)

        limite.comprobar("laura@test.com")
    }

    @Test
    fun `un login correcto pone el contador a cero`() {
        fallar(MAXIMO_INTENTOS_LOGIN - 1)
        limite.registrarAcierto("laura@test.com")
        fallar(MAXIMO_INTENTOS_LOGIN - 1)

        limite.comprobar("laura@test.com")
    }

    @Test
    fun `el bloqueo de un email no afecta a los demas`() {
        fallar(MAXIMO_INTENTOS_LOGIN)

        limite.comprobar("marcos@test.com")
    }
}
