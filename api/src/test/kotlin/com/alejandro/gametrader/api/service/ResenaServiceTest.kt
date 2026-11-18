package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.DeseoRequest
import com.alejandro.gametrader.api.dto.ResenaRequest
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.ComentarioResena
import com.alejandro.gametrader.api.model.Deseo
import com.alejandro.gametrader.api.model.MeGustaResena
import com.alejandro.gametrader.api.model.Resena
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.repository.AmistadRepository
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.ComentarioResenaRepository
import com.alejandro.gametrader.api.repository.MeGustaResenaRepository
import com.alejandro.gametrader.api.repository.RecuentoResena
import com.alejandro.gametrader.api.repository.DeseoRepository
import com.alejandro.gametrader.api.repository.ModeloRepository
import com.alejandro.gametrader.api.repository.JuegoCatalogoRepository
import com.alejandro.gametrader.api.repository.PlataformaRepository
import com.alejandro.gametrader.api.repository.ProductoRepository
import com.alejandro.gametrader.api.repository.ResenaRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import java.util.Optional
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Reglas de las reseñas y de la lista de deseos: una reseña por juego (que se puede cambiar), solo su
// autor la borra, el feed de amigos sin amigos sale vacío, un juego no se repite en la lista de deseos,
// un "me gusta" no se duplica, los recuentos salen bien y quién puede borrar un comentario
class ResenaServiceTest {

    private val resenaRepository = mock(ResenaRepository::class.java)
    private val deseoRepository = mock(DeseoRepository::class.java)
    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val amistadRepository = mock(AmistadRepository::class.java)
    private val productoRepository = mock(ProductoRepository::class.java)
    private val plataformaRepository = mock(PlataformaRepository::class.java)
    private val catalogo = CatalogoService(plataformaRepository, productoRepository, mock(ModeloRepository::class.java), mock(JuegoCatalogoRepository::class.java))
    private val meGustaRepository = mock(MeGustaResenaRepository::class.java)
    private val comentarioRepository = mock(ComentarioResenaRepository::class.java)
    private val resenas = ResenaService(resenaRepository, usuarioRepository, amistadRepository, catalogo, meGustaRepository, comentarioRepository)
    private val comentarios = ComentarioService(comentarioRepository, resenaRepository, usuarioRepository)
    private val deseos = DeseoService(deseoRepository, usuarioRepository, mock(AnuncioRepository::class.java), catalogo)

    private val mario = anuncioDeLaura().producto

    @BeforeTest
    fun preparar() {
        `when`(usuarioRepository.findById(LAURA.id!!)).thenReturn(Optional.of(LAURA))
        `when`(plataformaRepository.findById(NES.id!!)).thenReturn(Optional.of(NES))
        `when`(productoRepository.findFirstByTituloIgnoreCaseAndPlataformaId("Super Mario Bros. 3", NES.id!!)).thenReturn(mario)
    }

    private fun peticion(puntuacion: Int, texto: String? = null) =
        ResenaRequest(titulo = "Super Mario Bros. 3", tipo = TipoProducto.JUEGO, plataformaId = NES.id, puntuacion = puntuacion, texto = texto)

    @Test
    fun `una reseña nueva se guarda con su puntuacion`() {
        `when`(resenaRepository.save(cualquiera<Resena>())).thenAnswer { (it.arguments[0] as Resena).apply { id = 1 } }

        val respuesta = resenas.resenar(LAURA.id!!, peticion(9, "Un clásico"))

        assertEquals(9, respuesta.puntuacion)
        assertEquals("Un clásico", respuesta.texto)
    }

    @Test
    fun `reseñar otra vez el mismo juego cambia la reseña en vez de crear otra`() {
        val existente = Resena(LAURA, mario, 6, "Regular", id = 1)
        `when`(resenaRepository.findByUsuarioIdAndProductoId(LAURA.id!!, mario.id!!)).thenReturn(existente)

        resenas.resenar(LAURA.id!!, peticion(10, "  "))

        assertEquals(10, existente.puntuacion)
        assertNull(existente.texto)
        verify(resenaRepository, never()).save(cualquiera<Resena>())
    }

    @Test
    fun `nadie puede borrar la reseña de otro`() {
        `when`(resenaRepository.findById(1)).thenReturn(Optional.of(Resena(LAURA, mario, 8, id = 1)))

        val error = assertFailsWith<ApiException> { resenas.borrar(MARCOS.id!!, 1) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
        verify(resenaRepository, never()).delete(cualquiera<Resena>())
    }

    @Test
    fun `el feed de amigos de alguien sin amigos sale vacio`() {
        `when`(amistadRepository.aceptadasDe(LAURA.id!!)).thenReturn(emptyList())

        assertTrue(resenas.feed(LAURA.id!!, soloAmigos = true).isEmpty())
    }

    @Test
    fun `un juego no se puede repetir en la lista de deseos`() {
        `when`(deseoRepository.existsByUsuarioIdAndProductoId(LAURA.id!!, mario.id!!)).thenReturn(true)

        val error = assertFailsWith<ApiException> {
            deseos.anadir(LAURA.id!!, DeseoRequest("Super Mario Bros. 3", TipoProducto.JUEGO, NES.id))
        }

        assertEquals(HttpStatus.CONFLICT, error.estado)
        verify(deseoRepository, never()).save(cualquiera<Deseo>())
    }

    @Test
    fun `nadie puede quitar un deseo de la lista de otro`() {
        `when`(deseoRepository.findById(4)).thenReturn(Optional.of(Deseo(LAURA, mario, id = 4)))

        val error = assertFailsWith<ApiException> { deseos.quitar(MARCOS.id!!, 4) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
    }

    @Test
    fun `dar me gusta dos veces no crea un segundo me gusta`() {
        val resena = Resena(LAURA, mario, 8, id = 1)
        `when`(resenaRepository.findById(1)).thenReturn(Optional.of(resena))
        `when`(meGustaRepository.findByUsuarioIdAndResenaId(MARCOS.id!!, 1)).thenReturn(MeGustaResena(MARCOS, resena, id = 5))
        `when`(meGustaRepository.countByResenaId(1)).thenReturn(1)

        val respuesta = resenas.darMeGusta(MARCOS.id!!, 1)

        assertEquals(1, respuesta.meGustas)
        assertTrue(respuesta.meGustaAMi)
        verify(meGustaRepository, never()).save(cualquiera<MeGustaResena>())
    }

    @Test
    fun `cada resena lleva sus me gusta, sus comentarios y si me gusta a mi`() {
        val resena = Resena(LAURA, mario, 8, id = 1)
        `when`(usuarioRepository.existsById(LAURA.id!!)).thenReturn(true)
        `when`(resenaRepository.findDelUsuario(LAURA.id!!)).thenReturn(listOf(resena))
        `when`(meGustaRepository.contarPorResena(listOf(1L))).thenReturn(listOf(recuento(1, 3)))
        `when`(comentarioRepository.contarPorResena(listOf(1L))).thenReturn(listOf(recuento(1, 2)))
        `when`(meGustaRepository.resenasConMeGusta(MARCOS.id!!, listOf(1L))).thenReturn(listOf(1L))

        val respuesta = resenas.resenasDe(LAURA.id!!, lectorId = MARCOS.id).single()

        assertEquals(3, respuesta.meGustas)
        assertEquals(2, respuesta.numeroComentarios)
        assertTrue(respuesta.meGustaAMi)
    }

    @Test
    fun `el autor de la resena puede borrar un comentario de otro`() {
        val comentario = ComentarioResena(Resena(LAURA, mario, 8, id = 1), MARCOS, "Hola", id = 7)
        `when`(comentarioRepository.findById(7)).thenReturn(Optional.of(comentario))

        comentarios.borrar(LAURA.id!!, 7)

        verify(comentarioRepository).delete(comentario)
    }

    @Test
    fun `nadie mas puede borrar un comentario ajeno`() {
        val comentario = ComentarioResena(Resena(LAURA, mario, 8, id = 1), LAURA, "Hola", id = 7)
        `when`(comentarioRepository.findById(7)).thenReturn(Optional.of(comentario))

        val error = assertFailsWith<ApiException> { comentarios.borrar(MARCOS.id!!, 7) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
        verify(comentarioRepository, never()).delete(cualquiera<ComentarioResena>())
    }

    private fun recuento(id: Long, numero: Long) = object : RecuentoResena {
        override val resenaId = id
        override val cantidad = numero
    }
}
