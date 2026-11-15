package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.AnuncioResponse
import com.alejandro.gametrader.api.dto.DisponibleResponse
import com.alejandro.gametrader.api.dto.PerfilRequest
import com.alejandro.gametrader.api.dto.UsuarioResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.AnuncioService
import com.alejandro.gametrader.api.service.UsuarioService
import jakarta.validation.Valid
import org.springframework.core.io.InputStreamResource
import org.springframework.core.io.Resource
import org.springframework.http.CacheControl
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
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.nio.file.Files
import java.util.concurrent.TimeUnit

// Datos del usuario que hace la petición (el del token, rutas "/me") y la foto de perfil de cualquier usuario
@RestController
@RequestMapping("/api/usuarios")
class UsuarioController(
    private val usuarioService: UsuarioService,
    private val anuncioService: AnuncioService,
) {

    @GetMapping("/me")
    fun perfil(@AuthenticationPrincipal usuario: UsuarioAutenticado): UsuarioResponse =
        usuarioService.obtener(usuario.id)

    @PutMapping("/me")
    fun actualizarPerfil(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestBody peticion: PerfilRequest,
    ): UsuarioResponse = usuarioService.actualizarPerfil(usuario.id, peticion)

    @GetMapping("/me/anuncios")
    fun misAnuncios(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<AnuncioResponse> =
        anuncioService.delVendedor(usuario.id)

    @PostMapping("/me/foto", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun subirFoto(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @RequestPart("archivo") archivo: MultipartFile,
    ): UsuarioResponse = usuarioService.subirFoto(usuario.id, archivo)

    @DeleteMapping("/me/foto")
    fun quitarFoto(@AuthenticationPrincipal usuario: UsuarioAutenticado): UsuarioResponse =
        usuarioService.quitarFoto(usuario.id)

    // Si un nombre de usuario está libre. Pública, porque se usa en el registro mientras se escribe
    @GetMapping("/disponible")
    fun disponible(@RequestParam nombreUsuario: String): DisponibleResponse = usuarioService.disponible(nombreUsuario)

    // Pública, como el resto del perfil. Igual que las demás fotos, se envía leyendo el archivo poco a poco
    @GetMapping("/{id}/foto")
    fun descargarFoto(@PathVariable id: Long): ResponseEntity<Resource> {
        val foto = usuarioService.abrirFoto(id)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(foto.tipoContenido))
            .contentLength(foto.tamano)
            .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS))
            .body(InputStreamResource(Files.newInputStream(foto.ruta)))
    }
}
