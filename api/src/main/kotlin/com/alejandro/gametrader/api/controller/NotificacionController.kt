package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.NotificacionesResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.NotificacionService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

// Lo que tengo pendiente (mensajes, ofertas, contraofertas y solicitudes de amistad). Necesita token
@RestController
@RequestMapping("/api/notificaciones")
class NotificacionController(private val notificacionService: NotificacionService) {

    @GetMapping
    fun pendientes(@AuthenticationPrincipal usuario: UsuarioAutenticado): NotificacionesResponse =
        notificacionService.pendientes(usuario.id)
}
