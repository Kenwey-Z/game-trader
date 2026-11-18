package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.JuegoCatalogoResponse
import com.alejandro.gametrader.api.service.CatalogoService
import org.springframework.http.CacheControl
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.concurrent.TimeUnit

// Catálogo de juegos físicos: el buscador de los formularios y las carátulas. Público, como el resto del catálogo
@RestController
@RequestMapping("/api/catalogo/juegos")
class JuegoCatalogoController(private val catalogoService: CatalogoService) {

    // ?texto=zelda (título o código de serie, al menos dos letras) y, si se quiere, &plataformaId=2
    @GetMapping
    fun buscar(
        @RequestParam(required = false) texto: String?,
        @RequestParam(required = false) plataformaId: Long?,
    ): List<JuegoCatalogoResponse> = catalogoService.buscarJuegos(texto, plataformaId)

    @GetMapping("/{id}")
    fun juego(@PathVariable id: Long): JuegoCatalogoResponse = catalogoService.juego(id)

    // La carátula de un juego no cambia: el móvil la puede guardar en caché un mes sin volver a pedirla
    @GetMapping("/{id}/caratula")
    fun caratula(@PathVariable id: Long): ResponseEntity<ByteArray> =
        ResponseEntity.ok()
            .contentType(MediaType.IMAGE_JPEG)
            .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
            .body(catalogoService.caratula(id))
}
