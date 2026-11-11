package com.alejandro.gametrader.api.exception

import com.alejandro.gametrader.api.dto.ErrorResponse
import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component

// Escribe un error con el formato común de la API desde la capa de seguridad, que actúa antes
// de llegar a los controladores y por eso no pasa por GlobalExceptionHandler
@Component
class EscritorErrores(private val objectMapper: ObjectMapper) {

    fun escribir(
        respuesta: HttpServletResponse,
        estado: HttpStatus,
        mensaje: String,
        errores: Map<String, String> = emptyMap(),
    ) {
        respuesta.status = estado.value()
        respuesta.contentType = MediaType.APPLICATION_JSON_VALUE
        respuesta.characterEncoding = Charsets.UTF_8.name()
        objectMapper.writeValue(respuesta.outputStream, ErrorResponse(estado.value(), mensaje, errores))
    }
}
