package com.alejandro.gametrader.api.exception

import com.alejandro.gametrader.api.dto.ErrorResponse
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.multipart.MaxUploadSizeExceededException

// Convierte cualquier error en una respuesta JSON con el mismo formato
@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(ApiException::class)
    fun manejarApi(e: ApiException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(e.estado).body(ErrorResponse(e.estado.value(), e.message ?: "Error", e.errores))

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun manejarValidacion(e: MethodArgumentNotValidException): ResponseEntity<ErrorResponse> {
        val errores = e.bindingResult.fieldErrors.associate { it.field to (it.defaultMessage ?: "Valor no válido") }
        return ResponseEntity.badRequest()
            .body(ErrorResponse(HttpStatus.BAD_REQUEST.value(), "Hay datos no válidos", errores))
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun manejarCuerpoIlegible(e: HttpMessageNotReadableException): ResponseEntity<ErrorResponse> =
        respuesta(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es válido")

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun manejarTipoParametro(e: MethodArgumentTypeMismatchException): ResponseEntity<ErrorResponse> =
        respuesta(HttpStatus.BAD_REQUEST, "El parámetro '${e.name}' no es válido")

    @ExceptionHandler(MaxUploadSizeExceededException::class)
    fun manejarArchivoGrande(e: MaxUploadSizeExceededException): ResponseEntity<ErrorResponse> =
        respuesta(HttpStatus.PAYLOAD_TOO_LARGE, "La foto supera el tamaño máximo de 5 MB")

    @ExceptionHandler(Exception::class)
    fun manejarInesperado(e: Exception): ResponseEntity<ErrorResponse> {
        // Errores propios de Spring MVC (ruta inexistente, método no permitido, falta un parámetro...)
        // ya traen su código HTTP: se respeta en vez de convertirlos en un 500, con un mensaje en español
        if (e is org.springframework.web.ErrorResponse) {
            val estado = HttpStatus.resolve(e.statusCode.value()) ?: HttpStatus.INTERNAL_SERVER_ERROR
            return respuesta(estado, mensajeDeSpring(estado))
        }
        log.error("Error no controlado", e)
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor")
    }

    // Los mensajes de Spring vienen en inglés y con detalles internos: se cambian por uno claro para el usuario
    private fun mensajeDeSpring(estado: HttpStatus): String = when (estado) {
        HttpStatus.NOT_FOUND -> "La ruta no existe"
        HttpStatus.METHOD_NOT_ALLOWED -> "Esta ruta no admite ese método"
        HttpStatus.UNSUPPORTED_MEDIA_TYPE -> "El formato de los datos enviados no es válido"
        HttpStatus.NOT_ACCEPTABLE -> "La API no puede responder en el formato pedido"
        else -> if (estado.is4xxClientError) "La petición no es válida" else "Error interno del servidor"
    }

    private fun respuesta(estado: HttpStatus, mensaje: String) =
        ResponseEntity.status(estado).body(ErrorResponse(estado.value(), mensaje))
}
