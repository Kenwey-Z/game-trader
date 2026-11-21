package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.ElementoBibliotecaRequest
import com.alejandro.gametrader.api.dto.ValoracionRequest
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.ElementoBiblioteca
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.model.ValoracionBiblioteca
import com.alejandro.gametrader.api.repository.DeseoRepository
import com.alejandro.gametrader.api.repository.ElementoBibliotecaRepository
import com.alejandro.gametrader.api.repository.ResenaRepository
import com.alejandro.gametrader.api.repository.ModeloRepository
import com.alejandro.gametrader.api.repository.JuegoCatalogoRepository
import com.alejandro.gametrader.api.repository.PlataformaRepository
import com.alejandro.gametrader.api.repository.ProductoRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import com.alejandro.gametrader.api.repository.ValoracionBibliotecaRepository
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
import kotlin.test.assertTrue

// Permisos de la biblioteca (solo el dueño la modifica) y reglas de las valoraciones
class BibliotecaServiceTest {

    @TempDir
    lateinit var carpeta: Path

    private val elementoRepository = mock(ElementoBibliotecaRepository::class.java)
    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val valoracionRepository = mock(ValoracionBibliotecaRepository::class.java)
    private lateinit var biblioteca: BibliotecaService
    private val valoraciones = ValoracionService(valoracionRepository, usuarioRepository)

    private val peticion = ElementoBibliotecaRequest(
        titulo = "Super Mario Bros. 3",
        tipo = TipoProducto.JUEGO,
        plataformaId = 1,
        conservacion = EstadoConservacion.BUENO,
    )

    @BeforeTest
    fun preparar() {
        val catalogo = CatalogoService(mock(PlataformaRepository::class.java), mock(ProductoRepository::class.java), mock(ModeloRepository::class.java), mock(JuegoCatalogoRepository::class.java))
        biblioteca = BibliotecaService(
            elementoRepository, usuarioRepository, valoracionRepository, catalogo, AlmacenFotos(carpeta.toString()),
            mock(ResenaRepository::class.java), mock(DeseoRepository::class.java), mock(AvisoService::class.java),
        )
        `when`(usuarioRepository.findById(LAURA.id!!)).thenReturn(Optional.of(LAURA))
        `when`(usuarioRepository.findById(MARCOS.id!!)).thenReturn(Optional.of(MARCOS))
    }

    // Objeto de la biblioteca de Laura
    private fun objetoDeLaura() = ElementoBiblioteca(
        usuario = LAURA,
        producto = anuncioDeLaura().producto,
        conservacion = EstadoConservacion.BUENO,
        id = 30,
    ).also { `when`(elementoRepository.findById(30)).thenReturn(Optional.of(it)) }

    @Test
    fun `nadie puede editar un objeto de la biblioteca de otro`() {
        objetoDeLaura()
        val error = assertFailsWith<ApiException> { biblioteca.editar(MARCOS.id!!, 30, peticion) }
        assertEquals(HttpStatus.FORBIDDEN, error.estado)
    }

    @Test
    fun `nadie puede quitar un objeto de la biblioteca de otro`() {
        val objeto = objetoDeLaura()
        val error = assertFailsWith<ApiException> { biblioteca.quitar(MARCOS.id!!, 30) }
        assertEquals(HttpStatus.FORBIDDEN, error.estado)
        verify(elementoRepository, never()).delete(objeto)
    }

    @Test
    fun `el dueño si puede quitar sus objetos`() {
        val objeto = objetoDeLaura()
        biblioteca.quitar(LAURA.id!!, 30)
        verify(elementoRepository).delete(objeto)
    }

    @Test
    fun `nadie puede subir la foto de un objeto de otro`() {
        objetoDeLaura()
        val foto = org.springframework.mock.web.MockMultipartFile("archivo", "f.jpg", "image/jpeg", CABECERA_JPG)
        assertEquals(HttpStatus.FORBIDDEN, assertFailsWith<ApiException> { biblioteca.subirFoto(MARCOS.id!!, 30, foto) }.estado)
    }

    @Test
    fun `nadie puede valorar su propia biblioteca`() {
        val error = assertFailsWith<ApiException> { valoraciones.valorar(LAURA.id!!, LAURA.id!!, ValoracionRequest(5)) }
        assertEquals(HttpStatus.CONFLICT, error.estado)
    }

    @Test
    fun `una valoracion nueva se guarda con su puntuacion y su comentario`() {
        `when`(valoracionRepository.save(cualquiera<ValoracionBiblioteca>())).thenAnswer {
            (it.arguments[0] as ValoracionBiblioteca).apply { id = 8 }
        }

        val respuesta = valoraciones.valorar(MARCOS.id!!, LAURA.id!!, ValoracionRequest(4, "  Muy buena  "))

        assertEquals(4, respuesta.puntuacion)
        assertEquals("Muy buena", respuesta.comentario)
        assertEquals(MARCOS.id, respuesta.autor.id)
    }

    @Test
    fun `si ya la habia valorado, se cambia su valoracion en vez de crear otra`() {
        val existente = ValoracionBiblioteca(propietario = LAURA, autor = MARCOS, puntuacion = 2, comentario = "Regular", id = 8)
        `when`(valoracionRepository.findByPropietarioIdAndAutorId(LAURA.id!!, MARCOS.id!!)).thenReturn(existente)

        val respuesta = valoraciones.valorar(MARCOS.id!!, LAURA.id!!, ValoracionRequest(5))

        assertEquals(8, respuesta.id)
        assertEquals(5, existente.puntuacion)
        assertEquals(null, existente.comentario)
        verify(valoracionRepository, never()).save(cualquiera<ValoracionBiblioteca>())
    }

    @Test
    fun `se pueden tener como mucho 4 juegos favoritos`() {
        objetoDeLaura()
        `when`(elementoRepository.countByUsuarioIdAndDestacadoTrue(LAURA.id!!)).thenReturn(MAXIMO_FAVORITOS.toLong())

        val error = assertFailsWith<ApiException> { biblioteca.destacar(LAURA.id!!, 30, true) }

        assertEquals(HttpStatus.CONFLICT, error.estado)
    }

    @Test
    fun `con menos de 4 favoritos se puede destacar otro`() {
        val objeto = objetoDeLaura()
        `when`(elementoRepository.countByUsuarioIdAndDestacadoTrue(LAURA.id!!)).thenReturn(3)

        biblioteca.destacar(LAURA.id!!, 30, true)

        assertTrue(objeto.destacado)
    }

    @Test
    fun `nadie puede destacar un objeto de otra biblioteca`() {
        objetoDeLaura()

        val error = assertFailsWith<ApiException> { biblioteca.destacar(MARCOS.id!!, 30, true) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
    }
}
