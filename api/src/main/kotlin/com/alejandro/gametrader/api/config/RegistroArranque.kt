package com.alejandro.gametrader.api.config

import com.alejandro.gametrader.api.service.ActualizacionService
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.boot.info.BuildProperties
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component
import java.nio.file.Paths

// Escribe en el log, al terminar de arrancar, los datos que hacen falta para saber si la API está bien
// configurada: versión, puerto, carpeta de fotos, base de datos y si las actualizaciones de la app están activadas. La URL de la base de datos no lleva
// la contraseña, que va aparte, así que se puede mostrar sin riesgo
@Component
class RegistroArranque(
    private val version: BuildProperties,
    @Value("\${server.port}") private val puerto: Int,
    @Value("\${app.fotos.directorio}") private val directorioFotos: String,
    @Value("\${spring.datasource.url}") private val urlBaseDatos: String,
    @Value("\${spring.datasource.username}") private val usuarioBaseDatos: String,
    private val actualizaciones: ActualizacionService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @EventListener(ApplicationReadyEvent::class)
    fun alArrancar() {
        log.info("Game Trader API {} escuchando en el puerto {}", version.version, puerto)
        log.info("Carpeta de fotos: {}", Paths.get(directorioFotos).toAbsolutePath().normalize())
        log.info("Base de datos: {} (usuario {})", urlBaseDatos.substringBefore('?'), usuarioBaseDatos)
        if (actualizaciones.configurada) log.info("Actualizaciones de la app: activadas")
        else log.info("Actualizaciones de la app: desactivadas (falta GITHUB_TOKEN)")
    }
}
