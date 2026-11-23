package com.alejandro.gametrader.ui.componentes

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.JuegoCatalogo
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_portada_pendiente
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Buscador del catálogo de los formularios: con una letra no pregunta a la API, con dos o más trae los juegos, y
// limpiar quita los resultados
@OptIn(ExperimentalCoroutinesApi::class)
class BuscadorCatalogoTest {

    private val respuesta = """
        [{"id":40,"titulo":"The Legend of Zelda","plataformaId":1,"plataforma":"NES","region":"PAL",
          "caratulaUrl":"/api/catalogo/juegos/40/caratula"}]
    """.trimIndent()

    @Test
    fun con_una_letra_no_se_busca() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json(respuesta) }
        val buscador = BuscadorCatalogo(CatalogoRepository(entorno.api), backgroundScope)

        buscador.buscar("z", null)

        assertTrue(buscador.resultados.value.isEmpty())
        assertTrue(entorno.peticiones.none { it.url.encodedPath == "/api/catalogo/juegos" })
    }

    @Test
    fun si_no_encuentra_nada_la_busqueda_queda_hecha_y_vacia() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json("[]") }
        val buscador = BuscadorCatalogo(CatalogoRepository(entorno.api), backgroundScope)

        buscador.buscar("juego inventado", null)
        assertEquals(EstadoBusquedaCatalogo.BUSCANDO, buscador.estado.value)
        esperarA { buscador.estado.value == EstadoBusquedaCatalogo.HECHA }

        assertTrue(buscador.resultados.value.isEmpty())
        buscador.limpiar()
        assertEquals(EstadoBusquedaCatalogo.SIN_BUSCAR, buscador.estado.value)
    }

    @Test
    fun con_dos_letras_trae_los_juegos_con_su_region_y_su_caratula() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { json(respuesta) }
        val catalogo = CatalogoRepository(entorno.api)
        val buscador = BuscadorCatalogo(catalogo, backgroundScope)

        buscador.buscar("zelda", 1)
        esperarA { buscador.resultados.value.isNotEmpty() }

        val juego = buscador.resultados.value.single()
        assertEquals(RegionJuego.PAL, juego.region)
        assertEquals("http://servidor/api/catalogo/juegos/40/caratula", buscador.urlCaratula(juego))
        val peticion = entorno.peticiones.single { it.url.encodedPath == "/api/catalogo/juegos" }
        assertEquals("zelda", peticion.url.parameters["texto"])
        assertEquals("1", peticion.url.parameters["plataformaId"])

        buscador.limpiar()
        assertTrue(buscador.resultados.value.isEmpty())
    }

    private val sinCaratula = JuegoCatalogo(id = 50, titulo = "Kirby's Adventure", plataformaId = 1, plataforma = "NES", region = RegionJuego.PAL)

    @Test
    fun la_portada_se_manda_y_queda_como_enviada() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { respond("", HttpStatusCode.Accepted) }
        val buscador = BuscadorCatalogo(CatalogoRepository(entorno.api), backgroundScope)

        buscador.proponerCaratula(sinCaratula, byteArrayOf(1, 2, 3))
        esperarA { buscador.envioPortada.value?.estado == EstadoEnvioPortada.ENVIADA }

        val peticion = entorno.peticiones.single()
        assertEquals(HttpMethod.Post, peticion.method)
        assertEquals("/api/catalogo/juegos/50/caratula", peticion.url.encodedPath)
    }

    @Test
    fun si_ya_habia_una_pendiente_se_dice_asi() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) {
            json("""{"estado":409,"mensaje":"Ya","errores":{"portada":"pendiente"}}""", HttpStatusCode.Conflict)
        }
        val buscador = BuscadorCatalogo(CatalogoRepository(entorno.api), backgroundScope)

        buscador.proponerCaratula(sinCaratula, byteArrayOf(1, 2, 3))
        esperarA { buscador.envioPortada.value?.estado == EstadoEnvioPortada.ERROR }

        assertEquals(Mensaje.DeRecursos(Res.string.error_portada_pendiente), buscador.envioPortada.value?.error)
    }

    @Test
    fun una_foto_que_no_se_ha_podido_leer_no_se_manda() = runTest(UnconfinedTestDispatcher()) {
        val entorno = EntornoPrueba(backgroundScope) { respond("", HttpStatusCode.Accepted) }
        val buscador = BuscadorCatalogo(CatalogoRepository(entorno.api), backgroundScope)

        buscador.proponerCaratula(sinCaratula, null)

        assertEquals(EstadoEnvioPortada.ERROR, buscador.envioPortada.value?.estado)
        assertTrue(entorno.peticiones.isEmpty())
    }
}
