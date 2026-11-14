package com.alejandro.gametrader.datos

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.local.Favorito
import com.alejandro.gametrader.json
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Favoritos al día: el precio y el estado se actualizan, el precio de antes se guarda y los borrados se quitan
class FavoritoRepositoryTest {

    private fun favorito(id: Long, precio: Double, precioAnterior: Double? = null) = Favorito(
        anuncioId = id, titulo = "Zelda", plataforma = "Nintendo 64", precio = precio, conservacion = "BUENO",
        incluyeCaja = false, incluyeManual = true, rutaFoto = null, fechaGuardado = 1, precioAnterior = precioAnterior,
    )

    private fun anuncioJson(id: Long, precio: Double, estado: String = "DISPONIBLE") = """
        {"id":$id,"titulo":"Zelda","tipo":"JUEGO","plataformaId":3,"plataforma":"Nintendo 64","precio":$precio,
         "conservacion":"BUENO","incluyeCaja":false,"incluyeManual":true,"estado":"$estado",
         "fechaPublicacion":"2026-11-05T10:00:00","vendedor":{"id":2,"nombre":"Laura"}}
    """.trimIndent()

    @Test
    fun `si baja el precio se guarda el de antes y se devuelve el cambio`() = runTest {
        val entorno = EntornoPrueba(backgroundScope) { json(anuncioJson(1, 40.0, estado = "RESERVADO")) }
        entorno.favoritoDao.guardar(favorito(1, 50.0))
        val repositorio = FavoritoRepository(entorno.favoritoDao, AnuncioRepository(entorno.api))

        val cambios = repositorio.sincronizar()

        assertEquals(listOf(CambioPrecio(1, "Zelda", 50.0, 40.0)), cambios)
        val guardado = entorno.favoritoDao.datos.value.single()
        assertEquals(40.0, guardado.precio)
        assertEquals(50.0, guardado.precioAnterior)
        assertEquals("RESERVADO", guardado.estado)
    }

    @Test
    fun `si el precio no cambia no hay aviso y se mantiene el ultimo cambio`() = runTest {
        val entorno = EntornoPrueba(backgroundScope) { json(anuncioJson(1, 40.0)) }
        entorno.favoritoDao.guardar(favorito(1, 40.0, precioAnterior = 50.0))
        val repositorio = FavoritoRepository(entorno.favoritoDao, AnuncioRepository(entorno.api))

        assertTrue(repositorio.sincronizar().isEmpty())
        assertEquals(50.0, entorno.favoritoDao.datos.value.single().precioAnterior)
    }

    @Test
    fun `si el anuncio ya no existe se quita de favoritos`() = runTest {
        val entorno = EntornoPrueba(backgroundScope) { json("""{"estado":404,"mensaje":"No existe"}""", HttpStatusCode.NotFound) }
        entorno.favoritoDao.guardar(favorito(1, 40.0))
        val repositorio = FavoritoRepository(entorno.favoritoDao, AnuncioRepository(entorno.api))

        repositorio.sincronizar()

        assertNull(entorno.favoritoDao.datos.value.firstOrNull())
    }
}
