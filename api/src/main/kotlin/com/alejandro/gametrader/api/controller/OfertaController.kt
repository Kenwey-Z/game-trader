package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.CancelarReservaRequest
import com.alejandro.gametrader.api.dto.OfertaRequest
import com.alejandro.gametrader.api.dto.OfertaResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.OfertaService
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

// El "Buzón" de la app: ofertas que he hecho y ofertas que he recibido, y responderlas
@RestController
@RequestMapping("/api/ofertas")
class OfertaController(private val ofertaService: OfertaService) {

    @GetMapping("/enviadas")
    fun enviadas(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<OfertaResponse> =
        ofertaService.enviadas(usuario.id)

    @GetMapping("/recibidas")
    fun recibidas(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<OfertaResponse> =
        ofertaService.recibidas(usuario.id)

    // Aceptar y rechazar los usa quien tenga que responder: el vendedor a una oferta, el comprador a una contraoferta
    @PostMapping("/{id}/aceptar")
    fun aceptar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long): OfertaResponse =
        ofertaService.aceptar(usuario.id, id)

    @PostMapping("/{id}/rechazar")
    fun rechazar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long): OfertaResponse =
        ofertaService.rechazar(usuario.id, id)

    // El comprador o el vendedor cancelan una reserva (oferta aceptada), con un motivo opcional
    @PostMapping("/{id}/cancelar")
    fun cancelar(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @Valid @RequestBody peticion: CancelarReservaRequest,
    ): OfertaResponse = ofertaService.cancelar(usuario.id, id, peticion.motivo)

    // El vendedor propone otro precio (mismas reglas que el importe de una oferta)
    @PostMapping("/{id}/contraofertar")
    fun contraofertar(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @Valid @RequestBody peticion: OfertaRequest,
    ): OfertaResponse = ofertaService.contraofertar(usuario.id, id, peticion)
}
