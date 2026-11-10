package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.JuegoRequest
import com.alejandro.gametrader.api.dto.JuegoResponse
import com.alejandro.gametrader.api.dto.ResenaRequest
import com.alejandro.gametrader.api.dto.ResenaResponse
import com.alejandro.gametrader.api.dto.UsuarioResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.PerfilService
import jakarta.validation.Valid
import org.springframework.core.io.InputStreamResource
import org.springframework.core.io.Resource
import org.springframework.http.CacheControl
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.nio.file.Files
import java.util.concurrent.TimeUnit

// Personalización del perfil: foto, juegos favoritos y diario de reseñas
@RestController
@RequestMapping("/api/usuarios")
class PerfilController(private val perfilService: PerfilService) {

    @PostMapping("/me/foto", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun subirFoto(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @RequestPart("archivo") archivo: MultipartFile,
    ): UsuarioResponse = perfilService.subirFoto(usuario.id, archivo)

    // La foto se envía como flujo de bytes leído directamente del archivo
    @GetMapping("/{id}/foto")
    fun descargarFoto(@PathVariable id: Long): ResponseEntity<Resource> {
        val foto = perfilService.abrirFoto(id)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(foto.tipoContenido))
            .contentLength(foto.tamano)
            .cacheControl(CacheControl.maxAge(7, TimeUnit.DAYS))
            .body(InputStreamResource(Files.newInputStream(foto.ruta)))
    }

    @GetMapping("/{id}/favoritos")
    fun favoritos(@PathVariable id: Long): List<JuegoResponse> = perfilService.favoritosDe(id)

    // Sustituye mis favoritos por esta lista, en este orden (como mucho 4)
    @PutMapping("/me/favoritos")
    fun guardarFavoritos(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestBody juegos: List<@Valid JuegoRequest>,
    ): List<JuegoResponse> = perfilService.guardarFavoritos(usuario.id, juegos)

    @GetMapping("/{id}/resenas")
    fun resenas(@PathVariable id: Long): List<ResenaResponse> = perfilService.resenasDe(id)

    // Crea mi reseña de ese juego, o la cambia si ya lo había reseñado
    @PutMapping("/me/resenas")
    fun resenar(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestBody peticion: ResenaRequest,
    ): ResenaResponse = perfilService.resenar(usuario.id, peticion)

    @DeleteMapping("/me/resenas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun borrarResena(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long) =
        perfilService.borrarResena(usuario.id, id)
}
