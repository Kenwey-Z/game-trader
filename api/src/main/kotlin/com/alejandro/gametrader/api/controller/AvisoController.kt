package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.AvisoResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.AvisoService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

// Mis avisos (reservas canceladas y anuncios nuevos de mi lista de deseos). Necesita token
@RestController
@RequestMapping("/api/avisos")
class AvisoController(private val avisoService: AvisoService) {

    @GetMapping
    fun misAvisos(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<AvisoResponse> = avisoService.misAvisos(usuario.id)

    // La app lo llama al abrir la lista, para que el contador vuelva a cero
    @PostMapping("/leidos")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun marcarLeidos(@AuthenticationPrincipal usuario: UsuarioAutenticado) = avisoService.marcarLeidos(usuario.id)
}
