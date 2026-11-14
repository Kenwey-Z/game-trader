package com.alejandro.gametrader.ui.pantallas.chat

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.ChatRepository
import com.alejandro.gametrader.datos.OfertaRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.EstadoOferta
import com.alejandro.gametrader.modelo.TipoMensaje
import kotlinx.coroutines.launch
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

// Pruebas del chat: carga de la conversación, envío de mensajes, llegada de mensajes nuevos y ofertas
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
        return entorno to ChatViewModel(3, ChatRepository(entorno.api), OfertaRepository(entorno.api), entorno.sesion)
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

    // ---------- Ofertas en el chat ----------

    private fun ofertaJson(estado: String) = """
        {"id":7,"origen":"ANUNCIO","anuncioId":5,"titulo":"Sonic the Hedgehog 2","precioAnuncio":25.0,
         "estadoAnuncio":"DISPONIBLE","importe":22.0,"estado":"$estado","fecha":"2026-11-10T20:50:00",
         "comprador":{"id":3,"nombre":"Marcos"},"vendedor":{"id":2,"nombre":"Laura"}}
    """.trimIndent()

    private fun avisoJson(id: Long, autor: Long, tipo: String, estado: String) =
        """{"id":$id,"autorId":$autor,"tipo":"$tipo","texto":"22.00","fecha":"2026-11-10T20:5$id:00","leido":true,"oferta":${ofertaJson(estado)}}"""

    // API falsa: Marcos le ha hecho a Laura una oferta, que llega como mensaje 1. Si se acepta, llega el aviso 2
    private fun TestScope.crearConOferta(): Pair<EntornoPrueba, ChatViewModel> {
        var aceptada = false
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            val ruta = peticion.url.encodedPath
            when {
                ruta == "/api/conversaciones" -> json(conversacion)
                ruta.endsWith("/aceptar") -> {
                    aceptada = true
                    json(ofertaJson("ACEPTADA"))
                }
                peticion.url.parameters["desdeId"] == "1" ->
                    json(if (aceptada) "[${avisoJson(2, 2, "OFERTA_ACEPTADA", "ACEPTADA")}]" else "[]")
                else -> json("[${avisoJson(1, 3, "OFERTA", "PENDIENTE")}]")
            }
        }
        return entorno to ChatViewModel(3, ChatRepository(entorno.api), OfertaRepository(entorno.api), entorno.sesion)
    }

    @Test
    fun `una oferta llega al chat como tarjeta con su oferta`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crearConOferta()
        esperarA { viewModel.mensajes().isNotEmpty() }

        val tarjeta = viewModel.mensajes().single()
        assertEquals(TipoMensaje.OFERTA, tarjeta.tipo)
        assertEquals(EstadoOferta.PENDIENTE, tarjeta.oferta?.estado)
    }

    @Test
    fun `al aceptar desde el chat suena el aviso, la tarjeta se actualiza y llega la respuesta`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crearConOferta()
        esperarA { viewModel.mensajes().isNotEmpty() }
        var haSonado = false
        backgroundScope.launch { viewModel.ofertaAceptada.collect { haSonado = true } }

        viewModel.aceptar(viewModel.mensajes().first().oferta!!)

        esperarA { viewModel.mensajes().size == 2 }
        assertTrue(haSonado)
        assertTrue(viewModel.mensajes().all { it.oferta?.estado == EstadoOferta.ACEPTADA })
        assertEquals(TipoMensaje.OFERTA_ACEPTADA, viewModel.mensajes().last().tipo)
        assertEquals(1, entorno.peticiones.count { it.method == HttpMethod.Post && it.url.encodedPath == "/api/ofertas/7/aceptar" })
    }

    @Test
    fun `si el otro responde a la oferta, la tarjeta anterior deja de estar pendiente`() = runTest(UnconfinedTestDispatcher()) {
        var respondida = false
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            when {
                peticion.url.encodedPath == "/api/conversaciones" -> json(conversacion)
                peticion.url.parameters["desdeId"] == "1" ->
                    json(if (respondida) "[${avisoJson(2, 2, "OFERTA_RECHAZADA", "RECHAZADA")}]" else "[]")
                else -> json("[${avisoJson(1, 3, "OFERTA", "PENDIENTE")}]")
            }
        }
        val viewModel = ChatViewModel(3, ChatRepository(entorno.api), OfertaRepository(entorno.api), entorno.sesion)
        esperarA { viewModel.mensajes().isNotEmpty() }

        respondida = true
        viewModel.traerNuevos()
        esperarA { viewModel.mensajes().size == 2 }

        assertEquals(EstadoOferta.RECHAZADA, viewModel.mensajes().first().oferta?.estado)
    }

    @Test
    fun `al contraofertar desde el chat la tarjeta deja de estar pendiente y llega la contraoferta`() = runTest(UnconfinedTestDispatcher()) {
        var contraofertada = false
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            val ruta = peticion.url.encodedPath
            when {
                ruta == "/api/conversaciones" -> json(conversacion)
                ruta.endsWith("/contraofertar") -> {
                    contraofertada = true
                    json(ofertaJson("CONTRAOFERTA"))
                }
                peticion.url.parameters["desdeId"] == "1" ->
                    json(if (contraofertada) "[${avisoJson(2, 2, "CONTRAOFERTA", "CONTRAOFERTA")}]" else "[]")
                else -> json("[${avisoJson(1, 3, "OFERTA", "PENDIENTE")}]")
            }
        }
        val viewModel = ChatViewModel(3, ChatRepository(entorno.api), OfertaRepository(entorno.api), entorno.sesion)
        esperarA { viewModel.mensajes().isNotEmpty() }

        viewModel.abrirContraoferta(viewModel.mensajes().first().oferta!!)
        viewModel.contraofertar(25.0)
        esperarA { viewModel.mensajes().size == 2 }

        assertEquals(TipoMensaje.CONTRAOFERTA, viewModel.mensajes().last().tipo)
        assertEquals(EstadoOferta.CONTRAOFERTA, viewModel.mensajes().first().oferta?.estado)
        assertEquals(null, viewModel.estado.value.contraofertando)
    }
}
