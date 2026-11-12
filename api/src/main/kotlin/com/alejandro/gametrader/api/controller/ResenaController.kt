package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.DeseoRequest
import com.alejandro.gametrader.api.dto.DeseoResponse
import com.alejandro.gametrader.api.dto.ResenaRequest
import com.alejandro.gametrader.api.dto.ResenaResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.DeseoService
import com.alejandro.gametrader.api.service.ResenaService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

// Reseñas de juegos y listas de deseos. Ver las de cualquier usuario es público; el feed y los cambios
// necesitan token
@RestController
@RequestMapping("/api")
class ResenaController(
    private val resenaService: ResenaService,
    private val deseoService: DeseoService,
) {

    // Feed de reseñas: las últimas de todos, o solo las de mis amigos
    @GetMapping("/resenas")
    fun feed(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @RequestParam(defaultValue = "false") soloAmigos: Boolean,
    ): List<ResenaResponse> = resenaService.feed(usuario.id, soloAmigos)

    @GetMapping("/usuarios/{id}/resenas")
    fun resenasDe(@PathVariable id: Long): List<ResenaResponse> = resenaService.resenasDe(id)

    // Crea mi reseña de ese juego o, si ya lo había reseñado, la cambia
    @PutMapping("/usuarios/me/resenas")
    fun resenar(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestBody peticion: ResenaRequest,
    ): ResenaResponse = resenaService.resenar(usuario.id, peticion)

    @DeleteMapping("/usuarios/me/resenas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun borrarResena(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long) =
        resenaService.borrar(usuario.id, id)

    @GetMapping("/usuarios/{id}/deseos")
    fun deseosDe(@PathVariable id: Long): List<DeseoResponse> = deseoService.deseosDe(id)

    @PostMapping("/usuarios/me/deseos")
    @ResponseStatus(HttpStatus.CREATED)
    fun anadirDeseo(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestBody peticion: DeseoRequest,
    ): DeseoResponse = deseoService.anadir(usuario.id, peticion)

    @DeleteMapping("/usuarios/me/deseos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun quitarDeseo(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long) =
        deseoService.quitar(usuario.id, id)
}
