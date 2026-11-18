package com.alejandro.gametrader.datos

import com.alejandro.gametrader.EntornoPrueba
import com.alejandro.gametrader.datos.local.CLAVE_FAVORITOS_POR_SUBIR
import com.alejandro.gametrader.datos.local.Preferencia
import com.alejandro.gametrader.esperarA
import com.alejandro.gametrader.json
import com.alejandro.gametrader.modelo.Anuncio
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Favoritos en el servidor: se cargan de la API, el corazón cambia al momento y vuelve atrás si la API falla, y los
// favoritos que había en el dispositivo se suben una vez a la cuenta
class FavoritoRepositoryTest {

    private fun anuncioJson(id: Long, precio: Double) = """
        {"id":$id,"titulo":"Zelda","tipo":"JUEGO","plataformaId":1,"plataforma":"NES","precio":$precio,
         "conservacion":"BUENO","incluyeCaja":false,"incluyeManual":true,"estado":"DISPONIBLE",
         "fechaPublicacion":"2026-10-20T10:00:00","vendedor":{"id":2,"nombre":"Laura"},"fotos":[]}
    """.trimIndent()

    @Test
    fun `cargar trae los favoritos de la cuenta con el precio de cuando se guardaron`() = runTest {
        val entorno = EntornoPrueba(backgroundScope) {
            json("""[{"anuncio":${anuncioJson(1, 40.0)},"precioGuardado":50.0,"fecha":"2026-10-21T09:30:00"}]""")
        }
        val repositorio = FavoritoRepository(entorno.api, entorno.preferencias)

        val favoritos = repositorio.cargar()

        assertEquals(40.0, favoritos.single().anuncio.precio)
        assertEquals(50.0, favoritos.single().precioGuardado)
        assertEquals(setOf(1L), repositorio.ids.value)
    }

    @Test
    fun `si la API falla al guardar el corazon vuelve a como estaba`() = runTest {
        val entorno = EntornoPrueba(backgroundScope) { json("""{"estado":500,"mensaje":"Error"}""", HttpStatusCode.InternalServerError) }
        val repositorio = FavoritoRepository(entorno.api, entorno.preferencias)
        val anuncio = entorno.api.json.decodeFromString<Anuncio>(anuncioJson(1, 40.0))

        repositorio.alternar(anuncio, esFavorito = false)

        assertTrue(repositorio.ids.value.isEmpty())
    }

    @Test
    fun `los favoritos que habia en el dispositivo se suben a la cuenta una vez y se saltan los que ya no existen`() = runTest {
        val entorno = EntornoPrueba(backgroundScope) { peticion ->
            if (peticion.url.encodedPath.endsWith("/99")) json("""{"estado":404,"mensaje":"No existe"}""", HttpStatusCode.NotFound)
            else json("{}")
        }
        entorno.preferenciaDao.guardar(Preferencia(CLAVE_FAVORITOS_POR_SUBIR, "4,12,99"))
        esperarA { entorno.preferencias.actuales.favoritosPorSubir == listOf(4L, 12L, 99L) }
        val repositorio = FavoritoRepository(entorno.api, entorno.preferencias)

        repositorio.subirFavoritosAntiguos()

        val subidos = entorno.peticiones.filter { it.method == HttpMethod.Put }.map { it.url.encodedPath }
        assertEquals(
            listOf("/api/usuarios/me/favoritos/4", "/api/usuarios/me/favoritos/12", "/api/usuarios/me/favoritos/99"),
            subidos,
        )
        esperarA { entorno.preferencias.actuales.favoritosPorSubir.isEmpty() }
    }
}
