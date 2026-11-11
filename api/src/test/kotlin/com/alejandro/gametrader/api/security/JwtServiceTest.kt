package com.alejandro.gametrader.api.security

import com.alejandro.gametrader.api.model.Usuario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Pruebas unitarias del token: no necesitan base de datos ni arrancar Spring
class JwtServiceTest {

    private val secreto = "clave-de-pruebas-con-mas-de-treinta-y-dos-caracteres"
    private val jwtService = JwtService(secreto, 1)
    private val usuario = Usuario(nombre = "Prueba", email = "prueba@test.com", contrasenaHash = "x", id = 7L)

    @Test
    fun `un token generado devuelve el id de su usuario`() {
        val token = jwtService.generarToken(usuario)
        assertEquals(7L, jwtService.obtenerUsuarioId(token))
    }

    @Test
    fun `un token manipulado no es valido`() {
        val token = jwtService.generarToken(usuario)
        val manipulado = token.dropLast(2) + if (token.endsWith("AA")) "BB" else "AA"
        assertNull(jwtService.obtenerUsuarioId(manipulado))
    }

    @Test
    fun `un token firmado con otra clave no es valido`() {
        val otro = JwtService("otra-clave-distinta-que-tambien-tiene-32-caracteres", 1)
        assertNull(jwtService.obtenerUsuarioId(otro.generarToken(usuario)))
    }

    @Test
    fun `un texto que no es un token no es valido`() {
        assertNull(jwtService.obtenerUsuarioId("esto-no-es-un-token"))
    }
}
