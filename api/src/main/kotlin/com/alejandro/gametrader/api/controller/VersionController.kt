package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.VersionResponse
import org.springframework.boot.info.BuildProperties
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

// Nombre y versión de la API. La app lo usa en Ajustes para el botón "Probar conexión"
@RestController
class VersionController(private val propiedadesCompilacion: BuildProperties) {

    @GetMapping("/api/version")
    fun version(): VersionResponse = VersionResponse(nombre = "Game Trader API", version = propiedadesCompilacion.version)
}
