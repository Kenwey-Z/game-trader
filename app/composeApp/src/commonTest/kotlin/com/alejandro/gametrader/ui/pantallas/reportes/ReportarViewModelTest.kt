package com.alejandro.gametrader.ui.pantallas.reportes

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.ReporteRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.CategoriaReporte
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.EstadoReporte
import com.alejandro.gametrader.modelo.TipoReporte
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_maximo_fotos_reporte
import com.alejandro.gametrader.recursos.error_reportes_limite
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.Mensaje
import io.ktor.http.HttpStatusCode
import io.ktor.client.request.forms.MultiPartFormDataContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Reportes: se valida antes de enviar ("Otro" pide descripción), como mucho 3 fotos, el envío va en una sola
// petición multipart y el límite diario se explica
@OptIn(ExperimentalCoroutinesApi::class)
class ReportarViewModelTest {

    private val reporteJson =
        """{"id":7,"tipo":"ANUNCIO","categoria":"ESTAFA","asunto":"Pide pago por adelantado","estado":"ABIERTO","fecha":"2026-11-15T20:00:00","numeroFotos":1,"sobre":"Zelda"}"""

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    @Test
    fun `sin motivo ni asunto no se envia, y con Otro hace falta descripcion`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json(reporteJson, HttpStatusCode.Created) }
        val viewModel = ReportarViewModel(TipoReporte.ANUNCIO, 10, null, ReporteRepository(entorno.api))

        viewModel.enviar()
        assertEquals(ErrorCampo.OBLIGATORIO, viewModel.estado.value.errorCategoria)
        assertEquals(ErrorCampo.OBLIGATORIO, viewModel.estado.value.errorAsunto)

        viewModel.elegirCategoria(CategoriaReporte.OTRO)
        viewModel.cambiarAsunto("Algo raro")
        viewModel.enviar()
        assertEquals(ErrorCampo.OBLIGATORIO, viewModel.estado.value.errorDescripcion)
        assertTrue(entorno.peticiones.isEmpty())
    }

    @Test
    fun `como mucho 3 fotos`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json(reporteJson) }
        val viewModel = ReportarViewModel(TipoReporte.APP, null, null, ReporteRepository(entorno.api))

        viewModel.anadirFotos(List(4) { byteArrayOf(it.toByte()) })

        assertEquals(MAXIMO_FOTOS_REPORTE, viewModel.estado.value.fotos.size)
        assertEquals(Mensaje.DeRecursos(Res.string.error_maximo_fotos_reporte), viewModel.estado.value.error)
    }

    @Test
    fun `al enviar, los datos y las fotos van juntos y se da las gracias`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json(reporteJson, HttpStatusCode.Created) }
        val viewModel = ReportarViewModel(TipoReporte.ANUNCIO, 10, null, ReporteRepository(entorno.api))
        viewModel.elegirCategoria(CategoriaReporte.ESTAFA)
        viewModel.cambiarAsunto("Pide pago por adelantado")
        viewModel.anadirFotos(listOf(byteArrayOf(1)))

        viewModel.enviar()
        esperarA { viewModel.estado.value.enviado }

        val peticion = entorno.peticiones.single()
        assertEquals("/api/reportes", peticion.url.encodedPath)
        assertIs<MultiPartFormDataContent>(peticion.body)
        assertNull(viewModel.estado.value.error)
    }

    @Test
    fun `al llegar al limite diario se explica`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json("""{"estado":429,"mensaje":"Ya has enviado 5 reportes hoy"}""", HttpStatusCode.TooManyRequests) }
        val viewModel = ReportarViewModel(TipoReporte.USUARIO, null, 3, ReporteRepository(entorno.api))
        viewModel.elegirCategoria(CategoriaReporte.SPAM)
        viewModel.cambiarAsunto("Mensajes de publicidad")

        viewModel.enviar()
        esperarA { viewModel.estado.value.error != null && !viewModel.estado.value.enviando }

        assertEquals(Mensaje.DeRecursos(Res.string.error_reportes_limite), viewModel.estado.value.error)
    }

    @Test
    fun `mis reportes se cargan con su estado`() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json("[$reporteJson]") }
        val viewModel = MisReportesViewModel(ReporteRepository(entorno.api))

        viewModel.cargar()
        esperarA { viewModel.estado.value is EstadoCarga.Contenido }

        val reportes = (viewModel.estado.value as EstadoCarga.Contenido).datos
        assertEquals(EstadoReporte.ABIERTO, reportes.single().estado)
        assertEquals("Zelda", reportes.single().sobre)
    }
}
