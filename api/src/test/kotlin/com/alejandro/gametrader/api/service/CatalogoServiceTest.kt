package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Modelo
import com.alejandro.gametrader.api.model.Plataforma
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.repository.ModeloRepository
import com.alejandro.gametrader.api.repository.PlataformaRepository
import com.alejandro.gametrader.api.repository.ProductoRepository
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import java.util.Optional
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

// Reglas del catálogo: "Otra" va la última y el modelo de un anuncio tiene que ser de una consola de esa plataforma
class CatalogoServiceTest {

    private val plataformaRepository = mock(PlataformaRepository::class.java)
    private val modeloRepository = mock(ModeloRepository::class.java)
    private val servicio = CatalogoService(plataformaRepository, mock(ProductoRepository::class.java), modeloRepository)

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
}
