package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.AnuncioResponse
import com.alejandro.gametrader.api.dto.PerfilRequest
import com.alejandro.gametrader.api.dto.UsuarioResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.AnuncioService
import com.alejandro.gametrader.api.service.UsuarioService
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

// Datos del usuario que hace la petición (el del token)
@RestController
@RequestMapping("/api/usuarios/me")
class UsuarioController(
    private val usuarioService: UsuarioService,
    private val anuncioService: AnuncioService,
) {

    @GetMapping
    fun perfil(@AuthenticationPrincipal usuario: UsuarioAutenticado): UsuarioResponse =
        usuarioService.obtener(usuario.id)

    @PutMapping
    fun actualizarPerfil(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestBody peticion: PerfilRequest,
    ): UsuarioResponse = usuarioService.actualizarPerfil(usuario.id, peticion)

    @GetMapping("/anuncios")
    fun misAnuncios(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<AnuncioResponse> =
        anuncioService.delVendedor(usuario.id)
}
