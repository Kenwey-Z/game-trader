package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.OfertaResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.OfertaService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

// El "Buzón" de la app: ofertas que he hecho y ofertas que he recibido en mis anuncios
@RestController
@RequestMapping("/api/ofertas")
class OfertaController(private val ofertaService: OfertaService) {

    @GetMapping("/enviadas")
    fun enviadas(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<OfertaResponse> =
        ofertaService.enviadas(usuario.id)

    @GetMapping("/recibidas")
    fun recibidas(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<OfertaResponse> =
        ofertaService.recibidas(usuario.id)

    @PostMapping("/{id}/aceptar")
    fun aceptar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long): OfertaResponse =
        ofertaService.aceptar(usuario.id, id)

    @PostMapping("/{id}/rechazar")
    fun rechazar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long): OfertaResponse =
        ofertaService.rechazar(usuario.id, id)
}
