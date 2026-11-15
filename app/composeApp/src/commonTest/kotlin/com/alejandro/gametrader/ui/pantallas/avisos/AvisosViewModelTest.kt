package com.alejandro.gametrader.ui.pantallas.avisos

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.AvisoRepository
import com.alejandro.gametrader.datos.NotificacionRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.TipoAviso
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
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
import kotlin.test.assertTrue

// Avisos: se cargan, y si había alguno sin leer se marcan como leídos y se actualiza el contador
@OptIn(ExperimentalCoroutinesApi::class)
class AvisosViewModelTest {

    @BeforeTest
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    @Test
    fun `al abrir los avisos se marcan como leidos y el contador vuelve a cero`() = runTest(UnconfinedTestDispatcher()) {
        var leidos = false
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            when (peticion.url.encodedPath) {
                "/api/avisos/leidos" -> {
                    leidos = true
                    json("", HttpStatusCode.NoContent)
                }
                "/api/notificaciones" -> json("""{"avisosNoLeidos":${if (leidos) 0 else 1}}""")
                else -> json("""[{"id":1,"tipo":"DESEO_EN_VENTA","titulo":"Zelda","detalle":"30.00","anuncioId":4,"leido":false,"fecha":"2026-11-15T10:00:00"}]""")
            }
        }
        val notificaciones = NotificacionRepository(entorno.api)
        val viewModel = AvisosViewModel(AvisoRepository(entorno.api), notificaciones)

        viewModel.cargar()
        esperarA { leidos && notificaciones.actuales.value.avisosNoLeidos == 0L && viewModel.estado.value is EstadoCarga.Contenido }

        val aviso = (viewModel.estado.value as EstadoCarga.Contenido).datos.single()
        assertEquals(TipoAviso.DESEO_EN_VENTA, aviso.tipo)
        assertTrue(entorno.peticiones.any { it.method == HttpMethod.Post && it.url.encodedPath == "/api/avisos/leidos" })
    }
}
