package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.FotoService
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

// Descarga y borrado de las fotos de los anuncios. La subida está en AnuncioController
@RestController
@RequestMapping("/api/fotos")
class FotoController(private val fotoService: FotoService) {

    // La foto se envía como flujo de bytes leído directamente del archivo
    @GetMapping("/{id}")
    fun descargar(@PathVariable id: Long): ResponseEntity<Resource> {
        val foto = fotoService.abrir(id)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(foto.tipoContenido))
            .contentLength(foto.tamano)
            .cacheControl(CacheControl.maxAge(7, TimeUnit.DAYS))
            .body(InputStreamResource(Files.newInputStream(foto.ruta)))
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun borrar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long) =
        fotoService.borrar(usuario, id)
}
