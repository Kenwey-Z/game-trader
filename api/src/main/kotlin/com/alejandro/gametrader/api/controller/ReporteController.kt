package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.ReporteRequest
import com.alejandro.gametrader.api.dto.ReporteResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.ReporteService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile

// Reportes de anuncios, usuarios y problemas de la app. Necesita token
@RestController
@RequestMapping("/api/reportes")
class ReporteController(private val reporteService: ReporteService) {

    // Multipart: la parte "reporte" con los datos en JSON y, si hay, hasta 3 partes "fotos"
    @PostMapping(consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    @ResponseStatus(HttpStatus.CREATED)
    fun crear(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestPart("reporte") peticion: ReporteRequest,
        @RequestPart("fotos", required = false) fotos: List<MultipartFile>?,
    ): ReporteResponse = reporteService.crear(usuario.id, peticion, fotos.orEmpty())

    @GetMapping("/mios")
    fun misReportes(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<ReporteResponse> = reporteService.misReportes(usuario.id)
}
