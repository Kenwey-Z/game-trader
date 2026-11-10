package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.ImagenService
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
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.nio.file.Files
import java.util.concurrent.TimeUnit

@RestController
@RequestMapping("/api/imagenes")
class ImagenController(private val imagenService: ImagenService) {

    // La imagen se envía como flujo de bytes leído directamente del archivo
    @GetMapping("/{id}")
    fun descargar(@PathVariable id: Long): ResponseEntity<Resource> {
        val imagen = imagenService.abrir(id)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(imagen.tipoContenido))
            .contentLength(imagen.tamano)
            .cacheControl(CacheControl.maxAge(7, TimeUnit.DAYS))
            .body(InputStreamResource(Files.newInputStream(imagen.ruta)))
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun borrar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long) =
        imagenService.borrar(usuario, id)
}
