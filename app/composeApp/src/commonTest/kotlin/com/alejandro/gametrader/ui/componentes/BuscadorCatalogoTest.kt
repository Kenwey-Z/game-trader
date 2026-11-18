package com.alejandro.gametrader.ui.componentes

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.RegionJuego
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
}
