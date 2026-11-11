package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Foto
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.FotoRepository
import org.junit.jupiter.api.io.TempDir
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockMultipartFile
import java.nio.file.Files
import java.nio.file.Path
import java.util.Optional
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// Permisos y reglas de las fotos: solo el vendedor sube fotos, como mucho 5, solo imágenes,
// y borrar lo pueden hacer el vendedor o un administrador
class FotoServiceTest {

    @TempDir
    lateinit var carpeta: Path

    private val anuncioRepository = mock(AnuncioRepository::class.java)
    private val fotoRepository = mock(FotoRepository::class.java)
    private lateinit var servicio: FotoService

    private val jpg = MockMultipartFile("archivo", "foto.jpg", "image/jpeg", byteArrayOf(1, 2, 3))

    @BeforeTest
    fun preparar() {
        servicio = FotoService(anuncioRepository, fotoRepository, AlmacenFotos(carpeta.toString()), 5)
        `when`(fotoRepository.save(cualquiera<Foto>())).thenAnswer { invocacion ->
            (invocacion.arguments[0] as Foto).apply { id = 50 }
        }
    }

    @Test
    fun `el vendedor sube una foto y se guarda en disco con un nombre aleatorio`() {
        val anuncio = anuncioDeLaura()
        `when`(anuncioRepository.findById(10)).thenReturn(Optional.of(anuncio))

        val respuesta = servicio.subir(LAURA.id!!, 10, jpg)

        assertEquals("/api/fotos/50", respuesta.url)
        assertEquals(1, respuesta.posicion)
        val guardada = anuncio.fotos.single().archivo
        assertTrue(guardada.endsWith(".jpg") && guardada != "foto.jpg")
        assertTrue(Files.exists(carpeta.resolve(guardada)))
    }

    @Test
    fun `nadie puede subir fotos al anuncio de otro`() {
        `when`(anuncioRepository.findById(10)).thenReturn(Optional.of(anuncioDeLaura()))

        val error = assertFailsWith<ApiException> { servicio.subir(MARCOS.id!!, 10, jpg) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
    }

    @Test
    fun `un anuncio no puede tener mas de 5 fotos`() {
        val anuncio = anuncioDeLaura()
        repeat(5) { anuncio.fotos.add(Foto(anuncio = anuncio, archivo = "f$it.jpg", posicion = it + 1)) }
        `when`(anuncioRepository.findById(10)).thenReturn(Optional.of(anuncio))

        val error = assertFailsWith<ApiException> { servicio.subir(LAURA.id!!, 10, jpg) }

        assertEquals(HttpStatus.CONFLICT, error.estado)
    }

    @Test
    fun `solo se admiten imagenes JPG, PNG o WEBP`() {
        `when`(anuncioRepository.findById(10)).thenReturn(Optional.of(anuncioDeLaura()))
        val texto = MockMultipartFile("archivo", "notas.txt", "text/plain", byteArrayOf(1))

        val error = assertFailsWith<ApiException> { servicio.subir(LAURA.id!!, 10, texto) }

        assertEquals(HttpStatus.BAD_REQUEST, error.estado)
    }

    @Test
    fun `nadie puede borrar la foto del anuncio de otro`() {
        val anuncio = anuncioDeLaura()
        val foto = Foto(anuncio = anuncio, archivo = "a.jpg", posicion = 1, id = 7)
        `when`(fotoRepository.findById(7)).thenReturn(Optional.of(foto))

        val error = assertFailsWith<ApiException> { servicio.borrar(autenticado(MARCOS), 7) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
        verify(fotoRepository, never()).delete(foto)
    }

    @Test
    fun `un administrador puede borrar cualquier foto`() {
        val anuncio = anuncioDeLaura()
        val foto = Foto(anuncio = anuncio, archivo = "a.jpg", posicion = 1, id = 7)
        anuncio.fotos.add(foto)
        `when`(fotoRepository.findById(7)).thenReturn(Optional.of(foto))

        servicio.borrar(autenticado(ADMIN), 7)

        verify(fotoRepository).delete(foto)
        assertTrue(anuncio.fotos.isEmpty())
    }
}
