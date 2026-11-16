package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.ActualizacionResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.service.ActualizacionService
import com.alejandro.gametrader.api.service.PlataformaActualizacion
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody

// Actualizaciones de la app, con sesión iniciada: la de Android (APK) y la de escritorio (instalador de Windows).
// La app pregunta cuál es la última versión y, si es más nueva que la suya, descarga el archivo a través de la API
@RestController
@RequestMapping("/api/actualizacion")
class ActualizacionController(private val actualizacionService: ActualizacionService) {

    // 204 si no hay ninguna versión publicada para esa plataforma (o el servidor no tiene el token de GitHub).
    // Sin "plataforma", Android: así siguen funcionando las apps ya instaladas, que no la mandan
    @GetMapping
    fun ultima(@RequestParam(defaultValue = "android") plataforma: String): ResponseEntity<ActualizacionResponse> {
        val version = actualizacionService.ultimaVersion(leerPlataforma(plataforma)) ?: return ResponseEntity.noContent().build()
        return ResponseEntity.ok(ActualizacionResponse(version.codigo, version.nombre, version.notas, version.tamano))
    }

    // El APK se va pasando al móvil a medida que llega de GitHub
    @GetMapping("/apk")
    fun descargarApk(): ResponseEntity<StreamingResponseBody> = descargar(PlataformaActualizacion.ANDROID, "apk")

    // El instalador de Windows de la versión de escritorio
    @GetMapping("/escritorio")
    fun descargarInstalador(): ResponseEntity<StreamingResponseBody> = descargar(PlataformaActualizacion.ESCRITORIO, "exe")

    // La descarga se abre antes de responder, para que un fallo de GitHub llegue como un error normal y no como un
    // archivo cortado
    private fun descargar(plataforma: PlataformaActualizacion, extension: String): ResponseEntity<StreamingResponseBody> {
        val version = actualizacionService.ultimaVersion(plataforma) ?: throw ApiException.noEncontrado("No hay ninguna actualización")
        val archivo = actualizacionService.abrirDescarga(version)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(plataforma.tipoContenido))
            .contentLength(version.tamano)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"game-trader-${version.codigo}.$extension\"")
            .body(StreamingResponseBody { salida -> archivo.use { it.transferTo(salida) } })
    }

    private fun leerPlataforma(texto: String): PlataformaActualizacion =
        PlataformaActualizacion.entries.firstOrNull { it.name.equals(texto, ignoreCase = true) }
            ?: throw ApiException.peticionIncorrecta("La plataforma tiene que ser android o escritorio")
}
