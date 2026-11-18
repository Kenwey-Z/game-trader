package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.JuegoCatalogo
import com.alejandro.gametrader.api.model.Modelo
import com.alejandro.gametrader.api.model.Plataforma
import com.alejandro.gametrader.api.model.Producto
import com.alejandro.gametrader.api.model.RegionJuego
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.repository.JuegoCatalogoRepository
import com.alejandro.gametrader.api.repository.ModeloRepository
import com.alejandro.gametrader.api.repository.PlataformaRepository
import com.alejandro.gametrader.api.repository.ProductoRepository
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import java.util.Optional
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Reglas del catálogo: "Otra" va la última, el modelo de un anuncio tiene que ser de una consola de esa plataforma, y
// el buscador de juegos y los formularios que eligen un juego del catálogo
class CatalogoServiceTest {

    private val plataformaRepository = mock(PlataformaRepository::class.java)
    private val modeloRepository = mock(ModeloRepository::class.java)
    private val productoRepository = mock(ProductoRepository::class.java)
    private val juegoRepository = mock(JuegoCatalogoRepository::class.java)
    private val servicio = CatalogoService(plataformaRepository, productoRepository, modeloRepository, juegoRepository)

    private val playStation2 = Plataforma(nombre = "PlayStation 2", fabricante = "Sony", id = 24)
    private val slim = Modelo(plataforma = playStation2, nombre = "Slim", id = 7)

    @Test
    fun `la plataforma Otra sale siempre la ultima`() {
        val otra = Plataforma(nombre = PLATAFORMA_OTRA, fabricante = "Otra", id = 99)
        val wii = Plataforma(nombre = "Wii", fabricante = "Nintendo", id = 12)
        `when`(plataformaRepository.findAllByOrderByNombreAsc()).thenReturn(listOf(otra, playStation2, wii))

        val nombres = servicio.plataformas().map { it.nombre }

        assertEquals(listOf("PlayStation 2", "Wii", PLATAFORMA_OTRA), nombres)
    }

    @Test
    fun `sin modelo no se comprueba nada`() {
        assertNull(servicio.modeloDe(null, TipoProducto.JUEGO, 24))
    }

    @Test
    fun `un modelo de su plataforma se acepta`() {
        `when`(modeloRepository.findById(7)).thenReturn(Optional.of(slim))

        assertEquals(slim, servicio.modeloDe(7, TipoProducto.CONSOLA, 24))
    }

    @Test
    fun `un juego no puede llevar modelo`() {
        val error = assertFailsWith<ApiException> { servicio.modeloDe(7, TipoProducto.JUEGO, 24) }

        assertEquals(HttpStatus.BAD_REQUEST, error.estado)
    }

    @Test
    fun `el modelo tiene que ser de la misma plataforma`() {
        `when`(modeloRepository.findById(7)).thenReturn(Optional.of(slim))

        val error = assertFailsWith<ApiException> { servicio.modeloDe(7, TipoProducto.CONSOLA, 3) }

        assertEquals(HttpStatus.BAD_REQUEST, error.estado)
    }

    // ---------- Catálogo de juegos ----------

    private val zelda = JuegoCatalogo(
        plataforma = NES, titulo = "The Legend of Zelda", region = RegionJuego.PAL, nombreOriginal = "Legend of Zelda, The (Europe)",
        tieneCaratula = true, id = 40,
    )

    @Test
    fun `con menos de dos letras el buscador no busca`() {
        assertTrue(servicio.buscarJuegos("z", null).isEmpty())
        verify(juegoRepository, never()).buscar(cualquiera(), cualquiera(), cualquiera(), cualquiera(), cualquiera())
    }

    @Test
    fun `el buscador encuentra por cualquier parte del titulo y devuelve la carátula solo si la hay`() {
        `when`(juegoRepository.buscar(igual(null), igual("%zelda%"), igual("zelda%"), igual("% zelda%"), cualquiera())).thenReturn(listOf(zelda))

        val resultado = servicio.buscarJuegos("  Zelda ", null).single()

        assertEquals("The Legend of Zelda", resultado.titulo)
        assertEquals(RegionJuego.PAL, resultado.region)
        assertEquals("/api/catalogo/juegos/40/caratula", resultado.caratulaUrl)
    }

    @Test
    fun `un juego que no esta en el catalogo da error 400 en un formulario`() {
        `when`(juegoRepository.findById(99)).thenReturn(Optional.empty())

        val error = assertFailsWith<ApiException> { servicio.juegoDe(99) }

        assertEquals(HttpStatus.BAD_REQUEST, error.estado)
        assertNull(servicio.juegoDe(null))
    }

    @Test
    fun `si se elige un juego del catalogo manda su titulo y su plataforma y no lo escrito`() {
        `when`(plataformaRepository.findById(NES.id!!)).thenReturn(Optional.of(NES))
        `when`(productoRepository.findFirstByTituloIgnoreCaseAndPlataformaId("The Legend of Zelda", NES.id!!))
            .thenReturn(Producto(titulo = "The Legend of Zelda", tipo = TipoProducto.JUEGO, plataforma = NES, id = 8))

        val producto = servicio.productoDe("zelda nes", TipoProducto.ACCESORIO, 99, zelda)

        assertEquals(8, producto.id)
        assertEquals(TipoProducto.JUEGO, producto.tipo)
    }

    @Test
    fun `un juego sin caratula da 404 al pedirla`() {
        `when`(juegoRepository.caratula(40)).thenReturn(null)

        assertEquals(HttpStatus.NOT_FOUND, assertFailsWith<ApiException> { servicio.caratula(40) }.estado)
    }
}
