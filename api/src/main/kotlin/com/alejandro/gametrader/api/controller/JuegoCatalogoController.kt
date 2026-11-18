package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.JuegoCatalogoResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.CatalogoService
import com.alejandro.gametrader.api.service.PortadaService
import org.springframework.http.CacheControl
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.util.concurrent.TimeUnit

// Catálogo de juegos físicos: el buscador de los formularios y las carátulas. Público, como el resto del catálogo
@RestController
@RequestMapping("/api/catalogo/juegos")
class JuegoCatalogoController(private val catalogoService: CatalogoService, private val portadaService: PortadaService) {

    // ?texto=zelda (título o código de serie, al menos dos letras) y, si se quiere, &plataformaId=2
    @GetMapping
    fun buscar(
        @RequestParam(required = false) texto: String?,
        @RequestParam(required = false) plataformaId: Long?,
    ): List<JuegoCatalogoResponse> = catalogoService.buscarJuegos(texto, plataformaId)

    @GetMapping("/{id}")
    fun juego(@PathVariable id: Long): JuegoCatalogoResponse = catalogoService.juego(id)

    // Un usuario manda una portada para un juego que no tiene (multipart, campo "archivo"). Queda pendiente hasta que un
    // administrador la revisa en la app de gestión. Necesita token
    @PostMapping("/{id}/caratula", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun proponerCaratula(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @RequestParam("archivo") archivo: MultipartFile,
    ) = portadaService.proponer(usuario.id, id, archivo)

    // La carátula de un juego no cambia: el móvil la puede guardar en caché un mes sin volver a pedirla
    @GetMapping("/{id}/caratula")
    fun caratula(@PathVariable id: Long): ResponseEntity<ByteArray> =
        ResponseEntity.ok()
            .contentType(MediaType.IMAGE_JPEG)
            .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
            .body(catalogoService.caratula(id))
}
