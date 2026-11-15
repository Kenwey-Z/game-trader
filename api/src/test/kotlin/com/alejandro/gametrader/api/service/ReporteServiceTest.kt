package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.ReporteRequest
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.CategoriaReporte
import com.alejandro.gametrader.api.model.EstadoReporte
import com.alejandro.gametrader.api.model.Reporte
import com.alejandro.gametrader.api.model.TipoReporte
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.ReporteRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.mockito.Mockito.anyInt
import org.mockito.Mockito.anyLong
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.mail.MailSendException
import org.springframework.mock.web.MockMultipartFile
import java.util.Optional
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Reportes: cada tipo admite sus motivos, "Otro" pide descripción, no se reporta uno a sí mismo, hay un máximo
// de fotos y de reportes al día, y al soporte le llega el resumen
class ReporteServiceTest {

    private val reporteRepository = mock(ReporteRepository::class.java)
    private val usuarioRepository = mock(UsuarioRepository::class.java)
    private val anuncioRepository = mock(AnuncioRepository::class.java)
    private val almacen = mock(AlmacenFotos::class.java)
    private val correo = mock(CorreoService::class.java)
    private val servicio = ReporteService(reporteRepository, usuarioRepository, anuncioRepository, almacen, correo, maximoDiario = 5)

    @BeforeTest
    fun preparar() {
        `when`(usuarioRepository.findById(2)).thenReturn(Optional.of(LAURA))
        `when`(usuarioRepository.findById(3)).thenReturn(Optional.of(MARCOS))
        `when`(anuncioRepository.findById(10)).thenReturn(Optional.of(anuncioDeLaura()))
        `when`(reporteRepository.save(cualquiera<Reporte>())).thenAnswer { (it.arguments[0] as Reporte).apply { id = 50 } }
        `when`(almacen.guardar(cualquiera())).thenReturn("foto.jpg")
    }

    private fun peticion(
        tipo: TipoReporte = TipoReporte.ANUNCIO,
        categoria: CategoriaReporte = CategoriaReporte.ESTAFA,
        anuncioId: Long? = 10,
        usuarioId: Long? = null,
        descripcion: String? = null,
    ) = ReporteRequest(tipo, anuncioId, usuarioId, categoria, "Pide pago por adelantado", descripcion)

    private fun foto() = MockMultipartFile("fotos", "f.jpg", "image/jpeg", CABECERA_JPG)

    @Test
    fun `al reportar un anuncio queda abierto y se avisa al soporte`() {
        val respuesta = servicio.crear(3, peticion(), listOf(foto(), foto()))

        assertEquals(EstadoReporte.ABIERTO, respuesta.estado)
        assertEquals(2, respuesta.numeroFotos)
        assertEquals("Super Mario Bros. 3", respuesta.sobre)
        verify(correo).enviarReporte(
            igual(50L), igual("ANUNCIO"), igual("ESTAFA"), igual("Pide pago por adelantado"), cualquiera(), cualquiera(), cualquiera(), anyInt(),
        )
    }

    @Test
    fun `cada tipo solo admite sus motivos`() {
        val error = assertFailsWith<ApiException> { servicio.crear(3, peticion(tipo = TipoReporte.APP, categoria = CategoriaReporte.ESTAFA, anuncioId = null), emptyList()) }

        assertEquals("no_valida", error.errores["categoria"])
    }

    @Test
    fun `otro necesita descripcion`() {
        val error = assertFailsWith<ApiException> { servicio.crear(3, peticion(categoria = CategoriaReporte.OTRO, descripcion = "  "), emptyList()) }

        assertEquals("obligatoria", error.errores["descripcion"])
    }

    @Test
    fun `no se puede reportar el anuncio propio ni a uno mismo`() {
        assertEquals(HttpStatus.BAD_REQUEST, assertFailsWith<ApiException> { servicio.crear(2, peticion(), emptyList()) }.estado)
        assertEquals(
            HttpStatus.BAD_REQUEST,
            assertFailsWith<ApiException> {
                servicio.crear(3, peticion(tipo = TipoReporte.USUARIO, categoria = CategoriaReporte.ACOSO, anuncioId = null, usuarioId = 3), emptyList())
            }.estado,
        )
    }

    @Test
    fun `como mucho 3 fotos`() {
        val error = assertFailsWith<ApiException> { servicio.crear(3, peticion(), List(4) { foto() }) }

        assertEquals(HttpStatus.BAD_REQUEST, error.estado)
        verify(reporteRepository, never()).save(cualquiera())
    }

    @Test
    fun `al llegar al maximo diario no se admiten mas`() {
        `when`(reporteRepository.countByAutorIdAndFechaAfter(igual(3L), cualquiera())).thenReturn(5)

        val error = assertFailsWith<ApiException> { servicio.crear(3, peticion(), emptyList()) }

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, error.estado)
    }

    @Test
    fun `si el correo al soporte no sale el reporte se guarda igual`() {
        doThrow(MailSendException("sin conexión")).`when`(correo)
            .enviarReporte(anyLong(), cualquiera(), cualquiera(), cualquiera(), cualquiera(), cualquiera(), cualquiera(), anyInt())

        val respuesta = servicio.crear(3, peticion(tipo = TipoReporte.USUARIO, categoria = CategoriaReporte.SPAM, anuncioId = null, usuarioId = 2), emptyList())

        assertEquals("@laura", respuesta.sobre)
    }
}
