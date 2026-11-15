package com.alejandro.gametrader.datos

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.remoto.CABECERA_ERROR_NGROK
import com.alejandro.gametrader.datos.remoto.ErrorServidorApagado
import com.alejandro.gametrader.datos.remoto.ErrorSinConexion
import com.alejandro.gametrader.datos.remoto.EstadoConexion
import com.alejandro.gametrader.json
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Estado de la conexión: distingue "sin internet" de "servidor apagado", y vuelve a CONECTADO en cuanto responde
class ConexionTest {

    @Test
    fun `sin internet el error y el estado lo dicen`() = runTest {
        val entorno = EntornoPrueba(backgroundScope, hayInternet = false) { throw IllegalStateException("sin red") }

        assertFailsWith<ErrorSinConexion> { entorno.api.comprobarYLanzar() }
        assertEquals(EstadoConexion.SIN_INTERNET, entorno.api.conexion.value)
    }

    @Test
    fun `con internet pero sin respuesta es el servidor apagado`() = runTest {
        val entorno = EntornoPrueba(backgroundScope) { throw IllegalStateException("conexión rechazada") }

        assertFailsWith<ErrorServidorApagado> { entorno.api.comprobarYLanzar() }
        assertEquals(EstadoConexion.SERVIDOR_APAGADO, entorno.api.conexion.value)
    }

    @Test
    fun `si contesta ngrok en vez de la API tambien es el servidor apagado`() = runTest {
        val entorno = EntornoPrueba(backgroundScope) {
            respond("<html>offline</html>", HttpStatusCode.NotFound, headersOf(CABECERA_ERROR_NGROK, "ERR_NGROK_3200"))
        }

        assertFailsWith<ErrorServidorApagado> { entorno.api.comprobarYLanzar() }
        assertEquals(EstadoConexion.SERVIDOR_APAGADO, entorno.api.conexion.value)
    }

    @Test
    fun `cuando la API vuelve a responder el estado pasa a conectado`() = runTest {
        var encendida = false
        val entorno = EntornoPrueba(backgroundScope) {
            if (encendida) json("""{"nombre":"Game Trader API","version":"1.1.0"}""") else throw IllegalStateException("apagada")
        }
        entorno.api.comprobarConexion()
        assertEquals(EstadoConexion.SERVIDOR_APAGADO, entorno.api.conexion.value)

        encendida = true
        entorno.api.comprobarConexion()

        assertEquals(EstadoConexion.CONECTADO, entorno.api.conexion.value)
    }
}

// Petición cualquiera que lanza el error de conexión, para comprobar qué tipo de error es
private suspend fun com.alejandro.gametrader.datos.remoto.ClienteApi.comprobarYLanzar() {
    ejecutar { get(urlCompleta("/api/version")) }
}
