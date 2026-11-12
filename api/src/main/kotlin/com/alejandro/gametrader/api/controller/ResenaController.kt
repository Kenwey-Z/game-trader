package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.ComentarioRequest
import com.alejandro.gametrader.api.dto.ComentarioResponse
import com.alejandro.gametrader.api.dto.DeseoRequest
import com.alejandro.gametrader.api.dto.DeseoResponse
import com.alejandro.gametrader.api.dto.MeGustaResponse
import com.alejandro.gametrader.api.dto.ResenaRequest
import com.alejandro.gametrader.api.dto.ResenaResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.ComentarioService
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

// Reseñas de juegos con sus "me gusta" y comentarios, y listas de deseos. Ver las de cualquier usuario y
// los comentarios es público; el feed y los cambios necesitan token
@RestController
@RequestMapping("/api")
class ResenaController(
    private val resenaService: ResenaService,
    private val deseoService: DeseoService,
    private val comentarioService: ComentarioService,
) {

    // Feed de reseñas: las últimas de todos, o solo las de mis amigos
    @GetMapping("/resenas")
    fun feed(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @RequestParam(defaultValue = "false") soloAmigos: Boolean,
    ): List<ResenaResponse> = resenaService.feed(usuario.id, soloAmigos)

    // Público. Si llega con token, cada reseña dice si ya le he dado "me gusta"
    @GetMapping("/usuarios/{id}/resenas")
    fun resenasDe(
        @AuthenticationPrincipal usuario: UsuarioAutenticado?,
        @PathVariable id: Long,
    ): List<ResenaResponse> = resenaService.resenasDe(id, usuario?.id)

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

    @GetMapping("/resenas/{id}")
    fun resena(@AuthenticationPrincipal usuario: UsuarioAutenticado?, @PathVariable id: Long): ResenaResponse =
        resenaService.resena(id, usuario?.id)

    @PutMapping("/resenas/{id}/me-gusta")
    fun darMeGusta(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long): MeGustaResponse =
        resenaService.darMeGusta(usuario.id, id)

    @DeleteMapping("/resenas/{id}/me-gusta")
    fun quitarMeGusta(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long): MeGustaResponse =
        resenaService.quitarMeGusta(usuario.id, id)

    @GetMapping("/resenas/{id}/comentarios")
    fun comentarios(@PathVariable id: Long): List<ComentarioResponse> = comentarioService.comentariosDe(id)

    @PostMapping("/resenas/{id}/comentarios")
    @ResponseStatus(HttpStatus.CREATED)
    fun comentar(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @Valid @RequestBody peticion: ComentarioRequest,
    ): ComentarioResponse = comentarioService.comentar(usuario.id, id, peticion)

    // Lo borra quien lo escribió o el autor de la reseña
    @DeleteMapping("/comentarios/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun borrarComentario(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long) =
        comentarioService.borrar(usuario.id, id)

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
