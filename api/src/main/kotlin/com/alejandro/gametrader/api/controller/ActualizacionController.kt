package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.ActualizacionResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.service.ActualizacionService
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody

// Actualizaciones de la app Android, con sesión iniciada. La app pregunta cuál es la última versión y, si
// es más nueva que la suya, descarga el APK a través de la API
@RestController
@RequestMapping("/api/actualizacion")
class ActualizacionController(private val actualizacionService: ActualizacionService) {

    // 204 si no hay ninguna versión publicada (o el servidor no tiene el token de GitHub)
    @GetMapping
    fun ultima(): ResponseEntity<ActualizacionResponse> {
        val version = actualizacionService.ultimaVersion() ?: return ResponseEntity.noContent().build()
        return ResponseEntity.ok(ActualizacionResponse(version.codigo, version.nombre, version.notas, version.tamano))
    }

    // El APK se va pasando al móvil a medida que llega de GitHub. La descarga se abre antes de responder, para que
    // un fallo de GitHub llegue como un error normal
    @GetMapping("/apk")
    fun descargar(): ResponseEntity<StreamingResponseBody> {
        val version = actualizacionService.ultimaVersion() ?: throw ApiException.noEncontrado("No hay ninguna actualización")
        val apk = actualizacionService.abrirDescarga(version)
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("application/vnd.android.package-archive"))
            .contentLength(version.tamano)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"game-trader-${version.codigo}.apk\"")
            .body(StreamingResponseBody { salida -> apk.use { it.transferTo(salida) } })
    }
}
