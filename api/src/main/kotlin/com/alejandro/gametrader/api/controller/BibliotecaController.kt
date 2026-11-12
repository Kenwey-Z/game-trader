package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.DestacadoRequest
import com.alejandro.gametrader.api.dto.ElementoBibliotecaRequest
import com.alejandro.gametrader.api.dto.ElementoBibliotecaResponse
import com.alejandro.gametrader.api.dto.OfertaRequest
import com.alejandro.gametrader.api.dto.OfertaResponse
import com.alejandro.gametrader.api.dto.PerfilPublicoResponse
import com.alejandro.gametrader.api.dto.ValoracionRequest
import com.alejandro.gametrader.api.dto.ValoracionResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.BibliotecaService
import com.alejandro.gametrader.api.service.OfertaService
import com.alejandro.gametrader.api.service.ValoracionService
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
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.nio.file.Files
import java.util.concurrent.TimeUnit

// Biblioteca personal: mi biblioteca, la de otros usuarios con su perfil público y sus valoraciones,
// "Descubrir bibliotecas" y las ofertas sobre objetos de una biblioteca
@RestController
@RequestMapping("/api")
class BibliotecaController(
    private val bibliotecaService: BibliotecaService,
    private val valoracionService: ValoracionService,
    private val ofertaService: OfertaService,
) {

    // ---------- Mi biblioteca (con token) ----------

    @GetMapping("/usuarios/me/biblioteca")
    fun miBiblioteca(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<ElementoBibliotecaResponse> =
        bibliotecaService.bibliotecaDe(usuario.id)

    @PostMapping("/usuarios/me/biblioteca")
    @ResponseStatus(HttpStatus.CREATED)
    fun anadir(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestBody peticion: ElementoBibliotecaRequest,
    ): ElementoBibliotecaResponse = bibliotecaService.anadir(usuario.id, peticion)

    @PutMapping("/usuarios/me/biblioteca/{id}")
    fun editar(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @Valid @RequestBody peticion: ElementoBibliotecaRequest,
    ): ElementoBibliotecaResponse = bibliotecaService.editar(usuario.id, id, peticion)

    @DeleteMapping("/usuarios/me/biblioteca/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun quitar(@AuthenticationPrincipal usuario: UsuarioAutenticado, @PathVariable id: Long) =
        bibliotecaService.quitar(usuario.id, id)

    // Marca o desmarca un objeto de mi biblioteca como juego favorito (como mucho 4)
    @PutMapping("/usuarios/me/biblioteca/{id}/destacado")
    fun destacar(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @Valid @RequestBody peticion: DestacadoRequest,
    ): ElementoBibliotecaResponse = bibliotecaService.destacar(usuario.id, id, peticion.destacado!!)

    @PostMapping("/usuarios/me/biblioteca/{id}/foto", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun subirFoto(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @RequestPart("archivo") archivo: MultipartFile,
    ): ElementoBibliotecaResponse = bibliotecaService.subirFoto(usuario.id, id, archivo)

    // ---------- Bibliotecas de otros (públicas) ----------

    @GetMapping("/usuarios/{id}")
    fun perfilPublico(@PathVariable id: Long): PerfilPublicoResponse = bibliotecaService.perfilPublico(id)

    @GetMapping("/usuarios/{id}/biblioteca")
    fun bibliotecaDe(@PathVariable id: Long): List<ElementoBibliotecaResponse> = bibliotecaService.bibliotecaDe(id)

    @GetMapping("/usuarios/{id}/valoraciones")
    fun valoraciones(@PathVariable id: Long): List<ValoracionResponse> = valoracionService.valoracionesDe(id)

    // Crea mi valoración de esa biblioteca o la cambia si ya la había valorado
    @PutMapping("/usuarios/{id}/valoraciones")
    fun valorar(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @Valid @RequestBody peticion: ValoracionRequest,
    ): ValoracionResponse = valoracionService.valorar(usuario.id, id, peticion)

    @GetMapping("/bibliotecas")
    fun descubrir(
        @RequestParam(required = false) texto: String?,
        @RequestParam(required = false) plataformaId: Long?,
    ): List<PerfilPublicoResponse> = bibliotecaService.descubrir(texto, plataformaId)

    // La foto se envía como flujo de bytes leído directamente del archivo
    @GetMapping("/biblioteca/{id}/foto")
    fun descargarFoto(@PathVariable id: Long): ResponseEntity<Resource> {
        val foto = bibliotecaService.abrirFoto(id)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(foto.tipoContenido))
            .contentLength(foto.tamano)
            .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS))
            .body(InputStreamResource(Files.newInputStream(foto.ruta)))
    }

    @PostMapping("/biblioteca/{id}/ofertas")
    @ResponseStatus(HttpStatus.CREATED)
    fun hacerOferta(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @Valid @RequestBody peticion: OfertaRequest,
    ): OfertaResponse = ofertaService.crearEnBiblioteca(usuario.id, id, peticion)
}
