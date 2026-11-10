package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.AnuncioRequest
import com.alejandro.gametrader.api.dto.AnuncioResponse
import com.alejandro.gametrader.api.dto.CambioEstadoRequest
import com.alejandro.gametrader.api.dto.ImagenResponse
import com.alejandro.gametrader.api.dto.OfertaRequest
import com.alejandro.gametrader.api.dto.OfertaResponse
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.AnuncioService
import com.alejandro.gametrader.api.service.ImagenService
import com.alejandro.gametrader.api.service.OfertaService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.math.BigDecimal

@RestController
@RequestMapping("/api/anuncios")
class AnuncioController(
    private val anuncioService: AnuncioService,
    private val imagenService: ImagenService,
    private val ofertaService: OfertaService,
) {

    // Catálogo: todos los filtros son opcionales
    @GetMapping
    fun buscar(
        @RequestParam(required = false) plataformaId: Long?,
        @RequestParam(required = false) tipo: TipoProducto?,
        @RequestParam(required = false) estadoConservacion: EstadoConservacion?,
        @RequestParam(required = false) precioMin: BigDecimal?,
        @RequestParam(required = false) precioMax: BigDecimal?,
        @RequestParam(required = false) texto: String?,
    ): List<AnuncioResponse> =
        anuncioService.buscar(plataformaId, tipo, estadoConservacion, precioMin, precioMax, texto)

    @GetMapping("/{id}")
    fun obtener(@PathVariable id: Long): AnuncioResponse = anuncioService.obtener(id)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun crear(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestBody peticion: AnuncioRequest,
    ): AnuncioResponse = anuncioService.crear(usuario.id, peticion)

    @PutMapping("/{id}")
    fun actualizar(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @Valid @RequestBody peticion: AnuncioRequest,
    ): AnuncioResponse = anuncioService.actualizar(usuario.id, id, peticion)

    @PatchMapping("/{id}/estado")
    fun cambiarEstado(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @Valid @RequestBody peticion: CambioEstadoRequest,
    ): AnuncioResponse = anuncioService.cambiarEstado(usuario.id, id, peticion.estado!!)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun borrar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long) =
        anuncioService.borrar(usuario, id)

    // Subida de una foto (multipart/form-data, campo "archivo")
    @PostMapping("/{id}/imagenes", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @ResponseStatus(HttpStatus.CREATED)
    fun subirImagen(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @RequestPart("archivo") archivo: MultipartFile,
    ): ImagenResponse = imagenService.subir(usuario.id, id, archivo)

    @PostMapping("/{id}/ofertas")
    @ResponseStatus(HttpStatus.CREATED)
    fun hacerOferta(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @Valid @RequestBody peticion: OfertaRequest,
    ): OfertaResponse = ofertaService.crear(usuario.id, id, peticion)
}
