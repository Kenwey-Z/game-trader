package com.alejandro.gametrader.api.dto

import jakarta.validation.Validation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Reglas de la contraseña al registrarse: al menos 8 caracteres, con letras y números
class RegistroRequestTest {

    private val validador = Validation.buildDefaultValidatorFactory().validator

    private fun erroresDe(contrasena: String) =
        validador.validate(RegistroRequest(nombre = "Laura", email = "laura@test.com", contrasena = contrasena))
            .map { it.message }

    @Test
    fun `una contrasena con letras y numeros de 8 caracteres es valida`() {
        assertTrue(erroresDe("retro2026").isEmpty())
    }

    @Test
    fun `una contrasena corta no es valida`() {
        assertEquals(listOf("La contraseña debe tener entre 8 y 72 caracteres"), erroresDe("abc123"))
    }

    @Test
    fun `una contrasena solo de numeros no es valida`() {
        assertEquals(listOf("La contraseña tiene que llevar letras y números"), erroresDe("12345678"))
    }

    @Test
    fun `una contrasena solo de letras no es valida`() {
        assertEquals(listOf("La contraseña tiene que llevar letras y números"), erroresDe("abcdefgh"))
    }
}
