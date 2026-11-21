package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.AnuncioRequest
import com.alejandro.gametrader.api.dto.AnuncioResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Anuncio
import com.alejandro.gametrader.api.model.Completitud
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.RegionJuego
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.Rol
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.model.datosSancion
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import org.springframework.http.HttpStatus
import java.math.BigDecimal
import java.time.LocalDateTime
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Lógica de los anuncios: permisos del vendedor, reglas de edición y reutilización de productos
@Service
class AnuncioService(
    private val anuncioRepository: AnuncioRepository,
    private val catalogo: CatalogoService,
    private val usuarioRepository: UsuarioRepository,
    private val almacen: AlmacenFotos,
    private val avisoService: AvisoService,
) {

    // El catálogo muestra lo disponible y lo reservado (lo reservado aún puede quedar libre)
    @Transactional(readOnly = true)
    fun buscar(
        plataformaId: Long?,
        modeloId: Long?,
        vendedorId: Long?,
        tipo: TipoProducto?,
        conservacion: EstadoConservacion?,
        precioMin: BigDecimal?,
        precioMax: BigDecimal?,
        texto: String?,
        region: RegionJuego? = null,
        completitud: Completitud? = null,
    ): List<AnuncioResponse> =
        anuncioRepository.buscar(
            estados = listOf(EstadoAnuncio.DISPONIBLE, EstadoAnuncio.RESERVADO),
            vendedorId = vendedorId,
            plataformaId = plataformaId,
            modeloId = modeloId,
            tipo = tipo,
            conservacion = conservacion,
            precioMin = precioMin,
            precioMax = precioMax,
            texto = texto.limpio(),
            region = region,
            completitud = completitud?.name,
        ).map { it.toResponse() }

    @Transactional(readOnly = true)
    fun obtener(id: Long): AnuncioResponse = buscarEntidad(id).toResponse()

    @Transactional(readOnly = true)
    fun delVendedor(usuarioId: Long): List<AnuncioResponse> =
        anuncioRepository.findDelVendedor(usuarioId).map { it.toResponse() }

    @Transactional
    fun crear(usuarioId: Long, peticion: AnuncioRequest): AnuncioResponse {
        val vendedor = usuarioRepository.findById(usuarioId)
            .orElseThrow { ApiException.noEncontrado("El usuario no existe") }
        // Un usuario sancionado sin publicar no puede crear anuncios. La app lo reconoce por "publicar"
        if (!vendedor.puedePublicar()) {
            throw ApiException(
                HttpStatus.FORBIDDEN,
                "No puedes publicar anuncios",
                mapOf("publicar" to "sancion") + datosSancion(vendedor.motivoSinPublicar, vendedor.sinPublicarHasta),
            )
        }

        val juego = catalogo.juegoDe(peticion.juegoId)
        val anuncio = anuncioRepository.save(
            Anuncio(
                vendedor = vendedor,
                producto = catalogo.productoDe(peticion.titulo!!, peticion.tipo!!, peticion.plataformaId!!, juego),
                juego = juego,
                region = juego?.region ?: peticion.region,
                modelo = catalogo.modeloDe(peticion.modeloId, peticion.tipo!!, peticion.plataformaId!!),
                descripcion = peticion.descripcion?.trim()?.ifBlank { null },
                precio = peticion.precio!!,
                conservacion = peticion.conservacion!!,
                incluyeCaja = peticion.incluyeCaja,
                incluyeManual = peticion.incluyeManual,
                incluyeInsertos = peticion.incluyeInsertos,
            )
        )
        // A quien lo tiene en su lista de deseos le llega un aviso
        avisoService.avisarDeseos(anuncio)
        return anuncio.toResponse()
    }

    @Transactional
    fun actualizar(usuarioId: Long, id: Long, peticion: AnuncioRequest): AnuncioResponse {
        val anuncio = anuncioPropio(usuarioId, id)
        if (anuncio.estado == EstadoAnuncio.VENDIDO) {
            throw ApiException.conflicto("No se puede editar un anuncio vendido")
        }
        val juego = catalogo.juegoDe(peticion.juegoId)
        anuncio.producto = catalogo.productoDe(peticion.titulo!!, peticion.tipo!!, peticion.plataformaId!!, juego)
        anuncio.juego = juego
        anuncio.region = juego?.region ?: peticion.region
        anuncio.modelo = catalogo.modeloDe(peticion.modeloId, peticion.tipo!!, peticion.plataformaId!!)
        anuncio.descripcion = peticion.descripcion?.trim()?.ifBlank { null }
        // Si cambia el precio, se avisa a quien lo tiene en favoritos. compareTo y no equals: 40.0 y 40.00 son el mismo
        val precioAnterior = anuncio.precio
        anuncio.precio = peticion.precio!!
        if (precioAnterior.compareTo(anuncio.precio) != 0) avisoService.avisarCambioPrecio(anuncio, precioAnterior)
        anuncio.conservacion = peticion.conservacion!!
        anuncio.incluyeCaja = peticion.incluyeCaja
        anuncio.incluyeManual = peticion.incluyeManual
        anuncio.incluyeInsertos = peticion.incluyeInsertos
        return anuncio.toResponse()
    }

    // El vendedor marca su anuncio como disponible, reservado, vendido o retirado
    @Transactional
    fun cambiarEstado(usuarioId: Long, id: Long, nuevoEstado: EstadoAnuncio): AnuncioResponse {
        val anuncio = anuncioPropio(usuarioId, id)
        anuncio.estado = nuevoEstado
        anuncio.fechaVenta = if (nuevoEstado == EstadoAnuncio.VENDIDO) LocalDateTime.now() else null
        return anuncio.toResponse()
    }

    // Lo puede borrar su vendedor o un administrador
    @Transactional
    fun borrar(usuario: UsuarioAutenticado, id: Long) {
        val anuncio = buscarEntidad(id)
        if (anuncio.vendedor.id != usuario.id && usuario.rol != Rol.ADMIN) {
            throw ApiException.prohibido("Este anuncio no es tuyo")
        }
        val archivos = anuncio.fotos.map { it.archivo }
        anuncioRepository.delete(anuncio)
        almacen.borrarAlConfirmar(archivos)
    }

    private fun buscarEntidad(id: Long): Anuncio =
        anuncioRepository.findById(id).orElseThrow { ApiException.noEncontrado("El anuncio no existe") }

    private fun anuncioPropio(usuarioId: Long, id: Long): Anuncio {
        val anuncio = buscarEntidad(id)
        if (anuncio.vendedor.id != usuarioId) {
            throw ApiException.prohibido("Este anuncio no es tuyo")
        }
        return anuncio
    }
}
