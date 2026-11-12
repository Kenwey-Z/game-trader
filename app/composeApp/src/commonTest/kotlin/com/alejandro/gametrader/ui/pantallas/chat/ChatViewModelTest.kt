package com.alejandro.gametrader.ui.pantallas.chat

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.ChatRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

// Pruebas del chat: carga de la conversación, envío de mensajes y llegada de mensajes nuevos
@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private fun mensaje(id: Long, autor: Long, texto: String) =
        """{"id":$id,"autorId":$autor,"texto":"$texto","fecha":"2026-11-05T13:0$id:00","leido":true}"""

    private val conversacion = """{"id":1,"otroUsuario":{"id":3,"nombre":"Marcos"},"fechaUltimoMensaje":"2026-11-05T13:00:00","noLeidos":0}"""

    // API falsa: la conversación 1 con Marcos tiene dos mensajes; si se piden los posteriores al 2, llega el 3
    private fun TestScope.crear(fallaEnvio: Boolean = false): Pair<EntornoPrueba, ChatViewModel> {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            val ruta = peticion.url.encodedPath
            when {
                ruta == "/api/conversaciones" -> json(conversacion)
                ruta.endsWith("/mensajes") && peticion.method == HttpMethod.Post ->
                    if (fallaEnvio) json("""{"estado":500,"mensaje":"Error"}""", HttpStatusCode.InternalServerError)
                    else json(mensaje(9, 2, "Hola"), HttpStatusCode.Created)
                peticion.url.parameters["desdeId"] == "2" -> json("[${mensaje(3, 3, "Nuevo")}]")
                else -> json("[${mensaje(1, 3, "Uno")},${mensaje(2, 2, "Dos")}]")
            }
        }
        return entorno to ChatViewModel(3, ChatRepository(entorno.api), entorno.sesion)
    }

    private fun ChatViewModel.mensajes() = (estado.value.mensajes as? EstadoCarga.Contenido)?.datos.orEmpty()

    @Test
    fun `al abrir el chat se cargan los mensajes de la conversacion`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear()

        esperarA { viewModel.mensajes().isNotEmpty() }

        assertEquals(listOf("Uno", "Dos"), viewModel.mensajes().map { it.texto })
    }

    @Test
    fun `al traer los nuevos solo se piden los posteriores al ultimo`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()
        esperarA { viewModel.mensajes().size == 2 }

        viewModel.traerNuevos()
        esperarA { viewModel.mensajes().size == 3 }

        assertEquals("Nuevo", viewModel.mensajes().last().texto)
        assertTrue(entorno.peticiones.any { it.url.parameters["desdeId"] == "2" })
    }

    @Test
    fun `al enviar el mensaje se anade y el campo se vacia`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear()
        esperarA { viewModel.mensajes().size == 2 }

        viewModel.cambiarTexto("Hola")
        viewModel.enviar()
        esperarA { viewModel.mensajes().size == 3 }

        assertEquals("", viewModel.estado.value.texto)
    }

    @Test
    fun `un mensaje en blanco no se envia`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()
        esperarA { viewModel.mensajes().size == 2 }

        viewModel.cambiarTexto("   ")
        viewModel.enviar()

        assertTrue(entorno.peticiones.none { it.method == HttpMethod.Post && it.url.encodedPath.endsWith("/mensajes") })
    }

    @Test
    fun `si el envio falla el texto se queda escrito y se ve el error`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear(fallaEnvio = true)
        esperarA { viewModel.mensajes().size == 2 }

        viewModel.cambiarTexto("Hola")
        viewModel.enviar()
        esperarA { viewModel.estado.value.errorEnvio != null }

        assertEquals("Hola", viewModel.estado.value.texto)
        assertNotNull(viewModel.estado.value.errorEnvio)
    }
}
