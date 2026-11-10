package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.JuegoRequest
import com.alejandro.gametrader.api.dto.ResenaRequest
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Producto
import com.alejandro.gametrader.api.model.Resena
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.repository.JuegoFavoritoRepository
import com.alejandro.gametrader.api.repository.PlataformaRepository
import com.alejandro.gametrader.api.repository.ProductoRepository
import com.alejandro.gametrader.api.repository.ResenaRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.junit.jupiter.api.io.TempDir
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import java.nio.file.Path
import java.util.Optional
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Reglas de la personalización del perfil: favoritos y diario de reseñas
class PerfilServiceTest {

    @TempDir
    lateinit var carpeta: Path

    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val favoritoRepository = mock(JuegoFavoritoRepository::class.java)
    private val resenaRepository = mock(ResenaRepository::class.java)
    private val plataformaRepository = mock(PlataformaRepository::class.java)
    private val productoRepository = mock(ProductoRepository::class.java)
    private lateinit var servicio: PerfilService

    private val zelda = Producto(titulo = "Zelda", tipo = TipoProducto.JUEGO, plataforma = NES, id = 20)
    private val juego = JuegoRequest("Zelda", TipoProducto.JUEGO, 1)

    @BeforeTest
    fun preparar() {
        servicio = PerfilService(
            usuarioRepository, favoritoRepository, resenaRepository,
            CatalogoService(plataformaRepository, productoRepository), AlmacenFotos(carpeta.toString()),
        )
        `when`(usuarioRepository.findById(LAURA.id!!)).thenReturn(Optional.of(LAURA))
        `when`(plataformaRepository.findById(1)).thenReturn(Optional.of(NES))
        `when`(productoRepository.findFirstByTituloIgnoreCaseAndPlataformaId("Zelda", 1)).thenReturn(zelda)
    }

    @Test
    fun `no se pueden destacar mas de 4 favoritos`() {
        val error = assertFailsWith<ApiException> { servicio.guardarFavoritos(LAURA.id!!, List(5) { juego }) }
        assertEquals(HttpStatus.BAD_REQUEST, error.estado)
    }

    @Test
    fun `los favoritos no pueden repetirse`() {
        val error = assertFailsWith<ApiException> { servicio.guardarFavoritos(LAURA.id!!, listOf(juego, juego)) }
        assertEquals(HttpStatus.BAD_REQUEST, error.estado)
    }

    @Test
    fun `volver a resenar un juego cambia la resena en vez de crear otra`() {
        val existente = Resena(usuario = LAURA, producto = zelda, puntuacion = 4, texto = "Regular", id = 3)
        `when`(resenaRepository.findByUsuarioIdAndProductoId(LAURA.id!!, 20)).thenReturn(existente)

        val respuesta = servicio.resenar(LAURA.id!!, ResenaRequest("Zelda", TipoProducto.JUEGO, 1, 10, "  Obra maestra  "))

        assertEquals(3, respuesta.id)
        assertEquals(10, existente.puntuacion)
        assertEquals("Obra maestra", existente.texto)
        verify(resenaRepository, never()).save(cualquiera<Resena>())
    }

    @Test
    fun `nadie puede borrar la resena de otro`() {
        val resena = Resena(usuario = LAURA, producto = zelda, puntuacion = 8, id = 3)
        `when`(resenaRepository.findById(3)).thenReturn(Optional.of(resena))

        val error = assertFailsWith<ApiException> { servicio.borrarResena(MARCOS.id!!, 3) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
        verify(resenaRepository, never()).delete(resena)
    }
}
