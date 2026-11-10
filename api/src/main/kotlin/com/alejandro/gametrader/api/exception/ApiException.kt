package com.alejandro.gametrader.api.exception

import org.springframework.http.HttpStatus

// Error controlado de la API: lleva el código HTTP y un mensaje que la app puede mostrar al usuario
class ApiException(val estado: HttpStatus, mensaje: String) : RuntimeException(mensaje) {
    companion object {
        fun noEncontrado(mensaje: String) = ApiException(HttpStatus.NOT_FOUND, mensaje)
        fun prohibido(mensaje: String) = ApiException(HttpStatus.FORBIDDEN, mensaje)
        fun conflicto(mensaje: String) = ApiException(HttpStatus.CONFLICT, mensaje)
        fun peticionIncorrecta(mensaje: String) = ApiException(HttpStatus.BAD_REQUEST, mensaje)
    }
}
