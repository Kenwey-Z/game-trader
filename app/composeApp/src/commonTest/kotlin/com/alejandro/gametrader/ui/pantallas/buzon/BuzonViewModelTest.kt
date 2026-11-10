package com.alejandro.gametrader.ui.pantallas.buzon

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.OfertaRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.EstadoOferta
import com.alejandro.gametrader.modelo.OrigenOferta
import com.alejandro.gametrader.ui.componentes.EstadoCarga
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

// Pruebas del Buzón: carga de las dos pestañas, aceptar (con sonido y recarga) y rechazar
@OptIn(ExperimentalCoroutinesApi::class)
class BuzonViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    private fun ofertaJson(id: Long, estado: String, origen: String = "ANUNCIO", emails: Boolean = false) = """
        {"id":$id,"origen":"$origen","anuncioId":5,"titulo":"Sonic the Hedgehog 2","precioAnuncio":25.0,
         "estadoAnuncio":"DISPONIBLE","importe":22.0,"estado":"$estado","fecha":"2026-11-10T20:50:00",
         "comprador":{"id":3,"nombre":"Marcos","email":${if (emails) "\"marcos@test.com\"" else "null"}},
         "vendedor":{"id":2,"nombre":"Laura","email":${if (emails) "\"laura@test.com\"" else "null"}}}
    """.trimIndent()

    // API falsa con dos recibidas pendientes y una enviada; responde a aceptar y rechazar
    private fun TestScope.crear(): Pair<EntornoPrueba, BuzonViewModel> {
        var aceptada = false
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            val ruta = peticion.url.encodedPath
            when {
                ruta.endsWith("/aceptar") -> {
                    aceptada = true
                    json(ofertaJson(1, "ACEPTADA", emails = true))
                }
                ruta.endsWith("/rechazar") -> json(ofertaJson(2, "RECHAZADA"))
                ruta == "/api/ofertas/recibidas" -> json(
                    if (aceptada) "[${ofertaJson(1, "ACEPTADA", emails = true)},${ofertaJson(2, "RECHAZADA")}]"
                    else "[${ofertaJson(1, "PENDIENTE")},${ofertaJson(2, "PENDIENTE")}]",
                )
                else -> json("[${ofertaJson(9, "PENDIENTE", origen = "BIBLIOTECA")}]")
            }
        }
        return entorno to BuzonViewModel(OfertaRepository(entorno.api))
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
    fun `al aceptar suena el aviso y se recargan las recibidas con el email del comprador`() = runTest(UnconfinedTestDispatcher()) {
        val (entorno, viewModel) = crear()
        viewModel.cargar()
        esperarA { viewModel.estado.value.recibidas is EstadoCarga.Contenido }

        var haSonado = false
        backgroundScope.launch { viewModel.ofertaAceptada.collect { haSonado = true } }

        viewModel.aceptar(viewModel.recibidas().first())

        esperarA { haSonado }
        esperarA { viewModel.recibidas().first().estado == EstadoOferta.ACEPTADA }
        assertEquals("marcos@test.com", viewModel.recibidas().first().comprador.email)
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
        val viewModel = BuzonViewModel(OfertaRepository(entorno.api))
        viewModel.cargar()
        esperarA { viewModel.estado.value.recibidas is EstadoCarga.Contenido }

        viewModel.aceptar(viewModel.recibidas().first())
        esperarA { viewModel.estado.value.errorAccion != null && viewModel.estado.value.respondiendo == null }

        assertNotNull(viewModel.estado.value.errorAccion)
    }
}
