package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.PlataformaResponse
import com.alejandro.gametrader.api.dto.ProductoResponse
import com.alejandro.gametrader.api.service.CatalogoService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

// Datos de referencia para filtros y formularios: plataformas y productos
@RestController
@RequestMapping("/api")
class CatalogoController(private val catalogoService: CatalogoService) {

    @GetMapping("/plataformas")
    fun plataformas(): List<PlataformaResponse> = catalogoService.plataformas()

    // Sirve para sugerir títulos al publicar un anuncio
    @GetMapping("/productos")
    fun productos(
        @RequestParam(required = false) plataformaId: Long?,
        @RequestParam(required = false) texto: String?,
    ): List<ProductoResponse> = catalogoService.productos(plataformaId, texto)
}
