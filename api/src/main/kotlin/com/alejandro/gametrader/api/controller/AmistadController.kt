package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.RelacionResponse
import com.alejandro.gametrader.api.dto.SolicitudAmistadResponse
import com.alejandro.gametrader.api.dto.VendedorResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.AmistadService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

// Amigos del usuario conectado y sus solicitudes. Todo necesita token
@RestController
@RequestMapping("/api/amigos")
class AmistadController(private val amistadService: AmistadService) {

    @GetMapping
    fun amigos(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<VendedorResponse> =
        amistadService.amigos(usuario.id)

    @GetMapping("/solicitudes")
    fun solicitudes(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<SolicitudAmistadResponse> =
        amistadService.solicitudesRecibidas(usuario.id)

    // Qué relación tengo con ese usuario (para su perfil público)
    @GetMapping("/relacion/{usuarioId}")
    fun relacion(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable usuarioId: Long): RelacionResponse =
        amistadService.relacion(usuario.id, usuarioId)

    @PostMapping("/{usuarioId}")
    fun enviarSolicitud(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable usuarioId: Long): RelacionResponse =
        amistadService.enviarSolicitud(usuario.id, usuarioId)

    @PostMapping("/solicitudes/{id}/aceptar")
    fun aceptar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long): RelacionResponse =
        amistadService.aceptar(usuario.id, id)

    @DeleteMapping("/solicitudes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun rechazar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long) =
        amistadService.rechazar(usuario.id, id)

    // Deja de ser amigo de ese usuario o cancela la solicitud que le envié
    @DeleteMapping("/{usuarioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun eliminar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable usuarioId: Long) =
        amistadService.eliminar(usuario.id, usuarioId)
}
