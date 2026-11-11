package com.alejandro.gametrader.modelo

// Tipos de error de un campo de formulario. La pantalla los convierte en un texto en el idioma elegido
enum class ErrorCampo {
    OBLIGATORIO,
    EMAIL_NO_VALIDO,
    CONTRASENA_CORTA,
    CONTRASENAS_DISTINTAS,
    DEMASIADO_LARGO,
    URL_NO_VALIDA,
    IMPORTE_NO_VALIDO,
    IMPORTE_NO_POSITIVO,
}

// Reglas de validación de los formularios. Son las mismas que comprueba la API, para avisar
// al usuario antes de enviar nada. Cada función devuelve el error del campo, o null si es válido
object Validacion {
    private val patronEmail = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    private const val IMPORTE_MAXIMO = 999_999.99

    fun nombre(texto: String): ErrorCampo? = when {
        texto.isBlank() -> ErrorCampo.OBLIGATORIO
        texto.trim().length > 100 -> ErrorCampo.DEMASIADO_LARGO
        else -> null
    }

    fun email(texto: String): ErrorCampo? = when {
        texto.isBlank() -> ErrorCampo.OBLIGATORIO
        !patronEmail.matches(texto.trim()) -> ErrorCampo.EMAIL_NO_VALIDO
        texto.trim().length > 150 -> ErrorCampo.DEMASIADO_LARGO
        else -> null
    }

    // Contraseña nueva, al registrarse: entre 6 y 72 caracteres (el límite de BCrypt)
    fun contrasenaNueva(texto: String): ErrorCampo? = when {
        texto.isEmpty() -> ErrorCampo.OBLIGATORIO
        texto.length < 6 -> ErrorCampo.CONTRASENA_CORTA
        texto.length > 72 -> ErrorCampo.DEMASIADO_LARGO
        else -> null
    }

    fun repetirContrasena(contrasena: String, repetida: String): ErrorCampo? = when {
        repetida.isEmpty() -> ErrorCampo.OBLIGATORIO
        contrasena != repetida -> ErrorCampo.CONTRASENAS_DISTINTAS
        else -> null
    }

    fun obligatorio(texto: String): ErrorCampo? = if (texto.isBlank()) ErrorCampo.OBLIGATORIO else null

    // Campo opcional con una longitud máxima (ciudad, descripción, comentario...)
    fun opcional(texto: String, maximo: Int): ErrorCampo? =
        if (texto.trim().length > maximo) ErrorCampo.DEMASIADO_LARGO else null

    fun titulo(texto: String): ErrorCampo? = when {
        texto.isBlank() -> ErrorCampo.OBLIGATORIO
        texto.trim().length > 150 -> ErrorCampo.DEMASIADO_LARGO
        else -> null
    }

    fun urlServidor(texto: String): ErrorCampo? {
        val url = texto.trim()
        val sinProtocolo = url.removePrefix("http://").removePrefix("https://")
        return when {
            url.isEmpty() -> ErrorCampo.OBLIGATORIO
            url == sinProtocolo || sinProtocolo.isBlank() || sinProtocolo.contains(' ') -> ErrorCampo.URL_NO_VALIDA
            else -> null
        }
    }

    // Lee un importe escrito por el usuario, con coma o punto decimal y como mucho dos decimales
    fun leerImporte(texto: String): Double? {
        val normalizado = texto.trim().replace(',', '.')
        if (!Regex("^\\d{1,6}(\\.\\d{1,2})?$").matches(normalizado)) return null
        return normalizado.toDoubleOrNull()
    }

    fun importe(texto: String): ErrorCampo? {
        if (texto.isBlank()) return ErrorCampo.OBLIGATORIO
        val importe = leerImporte(texto) ?: return ErrorCampo.IMPORTE_NO_VALIDO
        return when {
            importe <= 0.0 -> ErrorCampo.IMPORTE_NO_POSITIVO
            importe > IMPORTE_MAXIMO -> ErrorCampo.IMPORTE_NO_VALIDO
            else -> null
        }
    }
}
