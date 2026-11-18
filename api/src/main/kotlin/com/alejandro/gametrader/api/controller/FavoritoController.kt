package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.FavoritoResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.FavoritoService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

// Mis favoritos, guardados en el servidor para verlos igual en el móvil y en el ordenador. Necesita token.
// PUT guarda y DELETE quita, y los dos se pueden repetir sin error
@RestController
@RequestMapping("/api/usuarios/me/favoritos")
class FavoritoController(private val favoritoService: FavoritoService) {

    @GetMapping
    fun misFavoritos(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<FavoritoResponse> =
        favoritoService.misFavoritos(usuario.id)

    @PutMapping("/{anuncioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun guardar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable anuncioId: Long) =
        favoritoService.guardar(usuario.id, anuncioId)

    @DeleteMapping("/{anuncioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun quitar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable anuncioId: Long) =
        favoritoService.quitar(usuario.id, anuncioId)
}
