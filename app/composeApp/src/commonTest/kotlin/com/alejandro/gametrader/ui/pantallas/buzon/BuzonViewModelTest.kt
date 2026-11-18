package com.alejandro.gametrader.ui.pantallas.buzon

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.NotificacionRepository
import com.alejandro.gametrader.datos.OfertaRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.EstadoOferta
import com.alejandro.gametrader.modelo.OrigenOferta
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_contraoferta_igual
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Pruebas del Buzón: carga de las dos pestañas, aceptar (con sonido y recarga) y rechazar
@OptIn(ExperimentalCoroutinesApi::class)
class BuzonViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private fun ofertaJson(id: Long, estado: String, origen: String = "ANUNCIO") = """
        {"id":$id,"origen":"$origen","anuncioId":5,"titulo":"Sonic the Hedgehog 2","precioAnuncio":25.0,
         "estadoAnuncio":"DISPONIBLE","importe":22.0,"estado":"$estado","fecha":"2026-11-10T20:50:00",
         "comprador":{"id":3,"nombre":"Marcos","ciudad":"Santiago de Compostela"},
         "vendedor":{"id":2,"nombre":"Laura","ciudad":"A Coruña"}}
    """.trimIndent()

    // API falsa con dos recibidas pendientes y una enviada; responde a aceptar, rechazar y contraofertar, y a las
    // notificaciones (con una oferta por responder mientras queden pendientes)
    private fun TestScope.crear(): Pair<EntornoPrueba, BuzonViewModel> {
        var aceptada = false
        var rechazada = false
        var contraofertada = false
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            val ruta = peticion.url.encodedPath
            when {
                ruta.endsWith("/aceptar") -> {
                    aceptada = true
                    json(ofertaJson(1, "ACEPTADA"))
                }
                ruta.endsWith("/rechazar") -> {
                    rechazada = true
                    json(ofertaJson(2, "RECHAZADA"))
                }
                ruta.endsWith("/contraofertar") -> {
                    contraofertada = true
                    json(ofertaJson(1, "CONTRAOFERTA"))
                }
                ruta == "/api/notificaciones" -> json("""{"ofertasPorResponder":${if (aceptada) 0 else 1}}""")
                ruta == "/api/ofertas/recibidas" -> json(
                    when {
                        aceptada -> "[${ofertaJson(1, "ACEPTADA")},${ofertaJson(2, "RECHAZADA")}]"
                        contraofertada -> "[${ofertaJson(1, "CONTRAOFERTA")},${ofertaJson(2, "PENDIENTE")}]"
                        rechazada -> "[${ofertaJson(1, "PENDIENTE")},${ofertaJson(2, "RECHAZADA")}]"
                        else -> "[${ofertaJson(1, "PENDIENTE")},${ofertaJson(2, "PENDIENTE")}]"
                    },
                )
                else -> json("[${ofertaJson(9, "PENDIENTE", origen = "BIBLIOTECA")}]")
            }
        }
        return entorno to BuzonViewModel(OfertaRepository(entorno.api), NotificacionRepository(entorno.api))
    }

    private fun BuzonViewModel.recibidas() = (estado.value.recibidas as EstadoCarga.Contenido).datos

    @Test
    fun `al abrir carga las ofertas recibidas y las enviadas`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear()
        viewModel.cargar()
        esperarA { viewModel.estado.value.recibidas is EstadoCarga.Contenido && viewModel.estado.value.enviadas is EstadoCarga.Contenido }

        assertEquals(2, viewModel.recibidas().size)
        val enviada = (viewModel.estado.value.enviadas as EstadoCarga.Contenido).datos.single()
        assertEquals(OrigenOferta.BIBLIOTECA, enviada.origen)
    }

    @Test
    fun `al aceptar suena el aviso y se recargan las recibidas`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()
        viewModel.cargar()
        esperarA { viewModel.estado.value.recibidas is EstadoCarga.Contenido }

        var haSonado = false
        backgroundScope.launch { viewModel.ofertaAceptada.collect { haSonado = true } }

        viewModel.aceptar(viewModel.recibidas().first())

        esperarA { haSonado }
        esperarA { viewModel.recibidas().first().estado == EstadoOferta.ACEPTADA }
        assertEquals(EstadoOferta.RECHAZADA, viewModel.recibidas()[1].estado)
        assertEquals(1, entorno.peticiones.count { it.method == HttpMethod.Post && it.url.encodedPath == "/api/ofertas/1/aceptar" })
    }

    @Test
    fun `al rechazar solo cambia esa oferta`() = runTest(UnconfinedTestDispatcher()) {
        val (_, viewModel) = crear()
        viewModel.cargar()
        esperarA { viewModel.estado.value.recibidas is EstadoCarga.Contenido }

        viewModel.rechazar(viewModel.recibidas()[1])
        esperarA { viewModel.recibidas()[1].estado == EstadoOferta.RECHAZADA }

        assertEquals(EstadoOferta.PENDIENTE, viewModel.recibidas()[0].estado)
    }

    @Test
    fun `si la API rechaza la respuesta se muestra el error`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath.endsWith("/aceptar")) json("""{"estado":409,"mensaje":"Esta oferta ya fue respondida"}""", HttpStatusCode.Conflict)
            else json("[${ofertaJson(1, "PENDIENTE")}]")
        }
        val viewModel = BuzonViewModel(OfertaRepository(entorno.api), NotificacionRepository(entorno.api))
        viewModel.cargar()
        esperarA { viewModel.estado.value.recibidas is EstadoCarga.Contenido }

        viewModel.aceptar(viewModel.recibidas().first())
        esperarA { viewModel.estado.value.errorAccion != null && viewModel.estado.value.respondiendo == null }

        assertNotNull(viewModel.estado.value.errorAccion)
    }

    @Test
    fun `al contraofertar se cierra el dialogo y la oferta queda en contraoferta`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()
        viewModel.cargar()
        esperarA { viewModel.estado.value.recibidas is EstadoCarga.Contenido }

        viewModel.abrirContraoferta(viewModel.recibidas().first())
        viewModel.contraofertar(25.0)
        esperarA { viewModel.recibidas().first().estado == EstadoOferta.CONTRAOFERTA }

        assertNull(viewModel.estado.value.contraofertando)
        assertTrue(entorno.peticiones.any { it.method == HttpMethod.Post && it.url.encodedPath == "/api/ofertas/1/contraofertar" })
    }

    @Test
    fun `si la contraoferta es igual a la oferta se dice dentro del dialogo`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath.endsWith("/contraofertar")) json("""{"estado":400,"mensaje":"Igual"}""", HttpStatusCode.BadRequest)
            else json("[${ofertaJson(1, "PENDIENTE")}]")
        }
        val viewModel = BuzonViewModel(OfertaRepository(entorno.api), NotificacionRepository(entorno.api))
        viewModel.cargar()
        esperarA { viewModel.estado.value.recibidas is EstadoCarga.Contenido }

        viewModel.abrirContraoferta(viewModel.recibidas().first())
        viewModel.contraofertar(22.0)
        esperarA { viewModel.estado.value.errorContraoferta != null && viewModel.estado.value.respondiendo == null }

        assertEquals(Mensaje.DeRecursos(Res.string.error_contraoferta_igual), viewModel.estado.value.errorContraoferta)
        assertNotNull(viewModel.estado.value.contraofertando)
    }

    @Test
    fun `al responder se actualizan los numeros de las notificaciones`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, _) = crear()
        val notificaciones = NotificacionRepository(entorno.api)
        val conAvisos = BuzonViewModel(OfertaRepository(entorno.api), notificaciones)
        conAvisos.cargar()
        esperarA { conAvisos.estado.value.recibidas is EstadoCarga.Contenido }
        notificaciones.actualizar()
        assertEquals(1, notificaciones.actuales.value.ofertasPorResponder)

        conAvisos.aceptar(conAvisos.recibidas().first())
        esperarA { notificaciones.actuales.value.ofertasPorResponder == 0L }
    }

    @Test
    fun `al cancelar una reserva se envia el motivo y se recarga`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath.endsWith("/cancelar")) json(ofertaJson(1, "CANCELADA"))
            else json("[${ofertaJson(1, "ACEPTADA")}]")
        }
        val viewModel = BuzonViewModel(OfertaRepository(entorno.api), NotificacionRepository(entorno.api))
        viewModel.cargar()
        esperarA { viewModel.estado.value.recibidas is EstadoCarga.Contenido }

        viewModel.cancelar(viewModel.recibidas().first(), "Me he equivocado")
        esperarA { entorno.peticiones.any { it.url.encodedPath == "/api/ofertas/1/cancelar" } && viewModel.estado.value.respondiendo == null }

        val peticion = entorno.peticiones.first { it.url.encodedPath == "/api/ofertas/1/cancelar" }
        assertTrue((peticion.body as io.ktor.http.content.TextContent).text.contains("Me he equivocado"))
    }

    // El comprador también puede cancelar la reserva, desde sus ofertas enviadas, y la lista se recarga con la
    // oferta ya cancelada
    @Test
    fun `el comprador cancela la reserva desde sus enviadas`() = runTest(UnconfinedTestDispatcher()) {
        var cancelada = false
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath.endsWith("/cancelar")) {
                cancelada = true
                json(ofertaJson(1, "CANCELADA"))
            } else {
                json("[${ofertaJson(1, if (cancelada) "CANCELADA" else "ACEPTADA")}]")
            }
        }
        val viewModel = BuzonViewModel(OfertaRepository(entorno.api), NotificacionRepository(entorno.api))
        viewModel.elegirPestana(PestanaBuzon.ENVIADAS)
        viewModel.cargar()
        esperarA { viewModel.estado.value.enviadas is EstadoCarga.Contenido }

        viewModel.cancelar(viewModel.enviadas().first(), "")
        esperarA { cancelada && viewModel.estado.value.respondiendo == null }

        assertNull(viewModel.estado.value.errorAccion)
        assertEquals(EstadoOferta.CANCELADA, viewModel.enviadas().first().estado)
    }

    private fun BuzonViewModel.enviadas() = (estado.value.enviadas as EstadoCarga.Contenido).datos
}
