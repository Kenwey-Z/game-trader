package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.AnuncioRequest
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.JuegoCatalogo
import com.alejandro.gametrader.api.model.Producto
import com.alejandro.gametrader.api.model.RegionJuego
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.ModeloRepository
import com.alejandro.gametrader.api.repository.JuegoCatalogoRepository
import com.alejandro.gametrader.api.repository.PlataformaRepository
import com.alejandro.gametrader.api.repository.ProductoRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// Permisos y reglas de los anuncios: solo el vendedor edita, el vendedor o un admin borran,
// un anuncio vendido no se edita y los productos se reutilizan
class AnuncioServiceTest {

    private val anuncioRepository = mock(AnuncioRepository::class.java)
    private val productoRepository = mock(ProductoRepository::class.java)
    private val plataformaRepository = mock(PlataformaRepository::class.java)
    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val almacen = mock(AlmacenFotos::class.java)
    private val avisoService = mock(AvisoService::class.java)
    private val juegoRepository = mock(JuegoCatalogoRepository::class.java)
    private val servicio = AnuncioService(anuncioRepository, CatalogoService(plataformaRepository, productoRepository, mock(ModeloRepository::class.java), juegoRepository), usuarioRepository, almacen, avisoService)

    private val peticion = AnuncioRequest(
        titulo = "Super Mario Bros. 3",
        tipo = TipoProducto.JUEGO,
        plataformaId = 1,
        precio = BigDecimal("35.00"),
        conservacion = EstadoConservacion.MUY_BUENO,
    )

    private fun existe(anuncio: com.alejandro.gametrader.api.model.Anuncio) {
        `when`(anuncioRepository.findById(anuncio.id!!)).thenReturn(Optional.of(anuncio))
    }

    @Test
    fun `nadie puede editar el anuncio de otro`() {
        existe(anuncioDeLaura())

        val error = assertFailsWith<ApiException> { servicio.actualizar(MARCOS.id!!, 10, peticion) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
    }

    @Test
    fun `un anuncio vendido no se puede editar`() {
        existe(anuncioDeLaura(EstadoAnuncio.VENDIDO))

        val error = assertFailsWith<ApiException> { servicio.actualizar(LAURA.id!!, 10, peticion) }

        assertEquals(HttpStatus.CONFLICT, error.estado)
    }

    @Test
    fun `nadie puede cambiar el estado del anuncio de otro`() {
        existe(anuncioDeLaura())

        val error = assertFailsWith<ApiException> { servicio.cambiarEstado(MARCOS.id!!, 10, EstadoAnuncio.VENDIDO) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
    }

    @Test
    fun `al marcarlo como vendido se guarda la fecha de venta, y al volver a disponible se quita`() {
        val anuncio = anuncioDeLaura()
        existe(anuncio)

        servicio.cambiarEstado(LAURA.id!!, 10, EstadoAnuncio.VENDIDO)
        assertNotNull(anuncio.fechaVenta)

        servicio.cambiarEstado(LAURA.id!!, 10, EstadoAnuncio.DISPONIBLE)
        assertNull(anuncio.fechaVenta)
    }

    @Test
    fun `otro usuario no puede borrar el anuncio`() {
        val anuncio = anuncioDeLaura()
        existe(anuncio)

        val error = assertFailsWith<ApiException> { servicio.borrar(autenticado(MARCOS), 10) }

        assertEquals(HttpStatus.FORBIDDEN, error.estado)
        verify(anuncioRepository, never()).delete(anuncio)
    }

    @Test
    fun `el vendedor y un administrador si pueden borrar el anuncio`() {
        val anuncio = anuncioDeLaura()
        existe(anuncio)

        servicio.borrar(autenticado(LAURA), 10)
        servicio.borrar(autenticado(ADMIN), 10)

        verify(anuncioRepository, org.mockito.Mockito.times(2)).delete(anuncio)
    }

    @Test
    fun `al publicar se reutiliza el producto si ya existe en esa plataforma`() {
        val existente = Producto(titulo = "Super Mario Bros. 3", tipo = TipoProducto.JUEGO, plataforma = NES, id = 5)
        `when`(usuarioRepository.findById(LAURA.id!!)).thenReturn(Optional.of(LAURA))
        `when`(plataformaRepository.findById(1)).thenReturn(Optional.of(NES))
        `when`(productoRepository.findFirstByTituloIgnoreCaseAndPlataformaId("Super Mario Bros. 3", 1)).thenReturn(existente)
        `when`(anuncioRepository.save(cualquiera<com.alejandro.gametrader.api.model.Anuncio>())).thenAnswer { invocacion ->
            (invocacion.arguments[0] as com.alejandro.gametrader.api.model.Anuncio).apply { id = 99 }
        }

        val respuesta = servicio.crear(LAURA.id!!, peticion)

        assertEquals(99, respuesta.id)
        verify(productoRepository, never()).save(cualquiera<Producto>())
    }

    @Test
    fun `al publicar con una plataforma que no existe se responde 400`() {
        `when`(usuarioRepository.findById(LAURA.id!!)).thenReturn(Optional.of(LAURA))
        `when`(plataformaRepository.findById(1)).thenReturn(Optional.empty())

        val error = assertFailsWith<ApiException> { servicio.crear(LAURA.id!!, peticion) }

        assertEquals(HttpStatus.BAD_REQUEST, error.estado)
    }

    // Para editar, el producto de la petición ya existe en esa plataforma
    private fun productoExistente() {
        `when`(plataformaRepository.findById(1)).thenReturn(Optional.of(NES))
        `when`(productoRepository.findFirstByTituloIgnoreCaseAndPlataformaId("Super Mario Bros. 3", 1))
            .thenReturn(Producto(titulo = "Super Mario Bros. 3", tipo = TipoProducto.JUEGO, plataforma = NES, id = 5))
    }

    @Test
    fun `al cambiar el precio se avisa a quien lo tiene en favoritos, con el precio de antes`() {
        val anuncio = anuncioDeLaura()
        existe(anuncio)
        productoExistente()

        servicio.actualizar(LAURA.id!!, 10, peticion)

        verify(avisoService).avisarCambioPrecio(anuncio, BigDecimal("40.00"))
    }

    @Test
    fun `si el precio es el mismo, aunque se escriba distinto, no se avisa`() {
        existe(anuncioDeLaura())
        productoExistente()

        servicio.actualizar(LAURA.id!!, 10, peticion.copy(precio = BigDecimal("40.0")))

        verify(avisoService, never()).avisarCambioPrecio(cualquiera(), cualquiera())
    }

    @Test
    fun `si se elige un juego del catalogo la region es la suya y no la escrita`() {
        val anuncio = anuncioDeLaura()
        existe(anuncio)
        productoExistente()
        val juego = JuegoCatalogo(
            plataforma = NES, titulo = "Super Mario Bros. 3", region = RegionJuego.PAL_ESP,
            nombreOriginal = "Super Mario Bros. 3 (Spain)", id = 7,
        )
        `when`(juegoRepository.findById(7)).thenReturn(Optional.of(juego))

        val respuesta = servicio.actualizar(LAURA.id!!, 10, peticion.copy(juegoId = 7, region = RegionJuego.NTSC_J))

        assertEquals(RegionJuego.PAL_ESP, respuesta.region)
    }
}
