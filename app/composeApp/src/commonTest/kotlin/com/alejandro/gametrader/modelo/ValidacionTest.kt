package com.alejandro.gametrader.modelo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Pruebas de las reglas de validación de los formularios
class ValidacionTest {

    @Test
    fun `el email tiene que tener un formato valido`() {
        assertEquals(ErrorCampo.OBLIGATORIO, Validacion.email("  "))
        assertEquals(ErrorCampo.EMAIL_NO_VALIDO, Validacion.email("laura"))
        assertEquals(ErrorCampo.EMAIL_NO_VALIDO, Validacion.email("laura@test"))
        assertNull(Validacion.email("laura@test.com"))
        assertNull(Validacion.email("  laura@test.com  "))
    }

    @Test
    fun `la contrasena nueva necesita al menos 6 caracteres`() {
        assertEquals(ErrorCampo.OBLIGATORIO, Validacion.contrasenaNueva(""))
        assertEquals(ErrorCampo.CONTRASENA_CORTA, Validacion.contrasenaNueva("abc1234"))
        assertEquals(ErrorCampo.CONTRASENA_DEBIL, Validacion.contrasenaNueva("12345678"))
        assertEquals(ErrorCampo.CONTRASENA_DEBIL, Validacion.contrasenaNueva("abcdefgh"))
        assertNull(Validacion.contrasenaNueva("retro2026"))
        assertEquals(ErrorCampo.DEMASIADO_LARGO, Validacion.contrasenaNueva("x".repeat(73)))
    }

    @Test
    fun `las dos contrasenas tienen que coincidir`() {
        assertEquals(ErrorCampo.CONTRASENAS_DISTINTAS, Validacion.repetirContrasena("123456", "123457"))
        assertNull(Validacion.repetirContrasena("123456", "123456"))
    }

    @Test
    fun `el nombre es obligatorio y tiene un maximo de 100 caracteres`() {
        assertEquals(ErrorCampo.OBLIGATORIO, Validacion.nombre(""))
        assertEquals(ErrorCampo.DEMASIADO_LARGO, Validacion.nombre("a".repeat(101)))
        assertNull(Validacion.nombre("Laura"))
    }

    @Test
    fun `la url del servidor tiene que empezar por http o https`() {
        assertEquals(ErrorCampo.OBLIGATORIO, Validacion.urlServidor(""))
        assertEquals(ErrorCampo.URL_NO_VALIDA, Validacion.urlServidor("servidor:8080"))
        assertEquals(ErrorCampo.URL_NO_VALIDA, Validacion.urlServidor("http://"))
        assertNull(Validacion.urlServidor("http://10.0.2.2:8080"))
        assertNull(Validacion.urlServidor("http://192.168.1.34:8080"))
        assertNull(Validacion.urlServidor("http://localhost:8080"))
        assertEquals(ErrorCampo.URL_SIN_HTTPS, Validacion.urlServidor("http://gametrader.example.com"))
        assertEquals(ErrorCampo.URL_SIN_HTTPS, Validacion.urlServidor("http://8.8.8.8:8080"))
        assertNull(Validacion.urlServidor("https://gametrader.example.com"))
        assertNull(Validacion.urlServidor("https://gametrader.local"))
    }

    @Test
    fun `el importe tiene que ser mayor que 0 y con dos decimales como mucho`() {
        assertEquals(ErrorCampo.OBLIGATORIO, Validacion.importe(""))
        assertEquals(ErrorCampo.IMPORTE_NO_POSITIVO, Validacion.importe("0"))
        assertEquals(ErrorCampo.IMPORTE_NO_POSITIVO, Validacion.importe("0,00"))
        assertEquals(ErrorCampo.IMPORTE_NO_VALIDO, Validacion.importe("-5"))
        assertEquals(ErrorCampo.IMPORTE_NO_VALIDO, Validacion.importe("12,345"))
        assertEquals(ErrorCampo.IMPORTE_NO_VALIDO, Validacion.importe("doce"))
        assertEquals(ErrorCampo.IMPORTE_NO_VALIDO, Validacion.importe("1000000"))
        assertNull(Validacion.importe("45"))
        assertNull(Validacion.importe("45,5"))
        assertNull(Validacion.importe("45.50"))
    }

    @Test
    fun `el precio maximo de un deseo se puede dejar vacio pero no mal escrito`() {
        assertNull(Validacion.importeOpcional(""))
        assertNull(Validacion.importeOpcional("30"))
        assertEquals(ErrorCampo.IMPORTE_NO_POSITIVO, Validacion.importeOpcional("0"))
        assertEquals(ErrorCampo.IMPORTE_NO_VALIDO, Validacion.importeOpcional("treinta"))
    }

    @Test
    fun `el importe se lee con coma o con punto`() {
        assertEquals(45.5, Validacion.leerImporte("45,5"))
        assertEquals(45.5, Validacion.leerImporte("45.5"))
        assertNull(Validacion.leerImporte("45,555"))
    }

    @Test
    fun `nombre de usuario de 3 a 30 letras sin tildes numeros punto o guion bajo`() {
        assertNull(Validacion.nombreUsuario("laura_p.84"))
        assertNull(Validacion.nombreUsuario("Laura"))
        assertEquals(ErrorCampo.OBLIGATORIO, Validacion.nombreUsuario(" "))
        assertEquals(ErrorCampo.NOMBRE_USUARIO_NO_VALIDO, Validacion.nombreUsuario("la"))
        assertEquals(ErrorCampo.NOMBRE_USUARIO_NO_VALIDO, Validacion.nombreUsuario("laura pérez"))
    }
}
