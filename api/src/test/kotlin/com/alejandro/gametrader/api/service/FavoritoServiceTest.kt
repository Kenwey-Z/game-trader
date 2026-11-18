package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Favorito
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.FavoritoRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import java.math.BigDecimal
import java.util.Optional
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Favoritos en el servidor: se guardan con el precio de ese momento, cada uno ve solo los suyos, y guardar o quitar
// dos veces no da error ni repite nada
class FavoritoServiceTest {

    private val favoritoRepository = mock(FavoritoRepository::class.java)
    private val anuncioRepository = mock(AnuncioRepository::class.java)
    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val servicio = FavoritoService(favoritoRepository, anuncioRepository, usuarioRepository)

    @Test
    fun `al guardar un favorito se apunta el precio que tiene ahora el anuncio`() {
        val anuncio = anuncioDeLaura()
        `when`(anuncioRepository.findById(anuncio.id!!)).thenReturn(Optional.of(anuncio))
        `when`(usuarioRepository.getReferenceById(MARCOS.id!!)).thenReturn(MARCOS)

        servicio.guardar(MARCOS.id!!, anuncio.id!!)

        val guardado = ArgumentCaptor.forClass(Favorito::class.java)
        verify(favoritoRepository).save(guardado.capture())
        assertEquals(MARCOS, guardado.value.usuario)
        assertEquals(anuncio, guardado.value.anuncio)
        assertEquals(BigDecimal("40.00"), guardado.value.precioGuardado)
    }

    @Test
    fun `guardar uno que ya esta en favoritos no lo repite`() {
        val anuncio = anuncioDeLaura()
        `when`(favoritoRepository.findByUsuarioIdAndAnuncioId(MARCOS.id!!, anuncio.id!!))
            .thenReturn(Favorito(usuario = MARCOS, anuncio = anuncio, precioGuardado = anuncio.precio, id = 1))

        servicio.guardar(MARCOS.id!!, anuncio.id!!)

        verify(favoritoRepository, never()).save(cualquiera<Favorito>())
    }

    @Test
    fun `no se puede guardar un anuncio que no existe`() {
        `when`(anuncioRepository.findById(99)).thenReturn(Optional.empty())

        val error = assertFailsWith<ApiException> { servicio.guardar(MARCOS.id!!, 99) }

        assertEquals(HttpStatus.NOT_FOUND, error.estado)
    }

    @Test
    fun `quitar borra el favorito, y quitar uno que no esta no da error`() {
        val anuncio = anuncioDeLaura()
        val favorito = Favorito(usuario = MARCOS, anuncio = anuncio, precioGuardado = anuncio.precio, id = 1)
        `when`(favoritoRepository.findByUsuarioIdAndAnuncioId(MARCOS.id!!, anuncio.id!!)).thenReturn(favorito)

        servicio.quitar(MARCOS.id!!, anuncio.id!!)
        servicio.quitar(MARCOS.id!!, 99)

        verify(favoritoRepository).delete(favorito)
    }

    @Test
    fun `cada usuario ve sus favoritos, con el anuncio como esta ahora y el precio de cuando lo guardo`() {
        val anuncio = anuncioDeLaura()
        `when`(favoritoRepository.findDelUsuario(MARCOS.id!!))
            .thenReturn(listOf(Favorito(usuario = MARCOS, anuncio = anuncio, precioGuardado = BigDecimal("50.00"), id = 1)))

        val favoritos = servicio.misFavoritos(MARCOS.id!!)

        assertEquals(1, favoritos.size)
        assertEquals(anuncio.id, favoritos.first().anuncio.id)
        assertEquals(BigDecimal("40.00"), favoritos.first().anuncio.precio)
        assertEquals(BigDecimal("50.00"), favoritos.first().precioGuardado)
        verify(favoritoRepository, never()).findDelUsuario(LAURA.id!!)
    }
}
