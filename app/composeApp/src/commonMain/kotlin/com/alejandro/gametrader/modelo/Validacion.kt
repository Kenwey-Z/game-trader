package com.alejandro.gametrader.modelo

// Tipos de error de un campo de formulario. La pantalla los convierte en un texto en el idioma elegido
enum class ErrorCampo {
    OBLIGATORIO,
    EMAIL_NO_VALIDO,
    CONTRASENA_CORTA,
    CONTRASENA_DEBIL,
    CONTRASENAS_DISTINTAS,
    DEMASIADO_LARGO,
    URL_NO_VALIDA,
    URL_SIN_HTTPS,
    IMPORTE_NO_VALIDO,
    IMPORTE_NO_POSITIVO,
    CODIGO_NO_VALIDO,
    NOMBRE_USUARIO_NO_VALIDO,
    NOMBRE_USUARIO_OCUPADO,
}

// Reglas de validación de los formularios. Son las mismas que comprueba la API, para avisar
// al usuario antes de enviar nada. Cada función devuelve el error del campo, o null si es válido
object Validacion {
    const val LONGITUD_MINIMA_CONTRASENA = 8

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

    // Contraseña nueva, al registrarse: entre 8 y 72 caracteres (el límite de BCrypt), con al menos una
    // letra y un número, para que no se pueda adivinar probando palabras o números sueltos
    fun contrasenaNueva(texto: String): ErrorCampo? = when {
        texto.isEmpty() -> ErrorCampo.OBLIGATORIO
        texto.length < LONGITUD_MINIMA_CONTRASENA -> ErrorCampo.CONTRASENA_CORTA
        texto.length > 72 -> ErrorCampo.DEMASIADO_LARGO
        texto.none { it.isLetter() } || texto.none { it.isDigit() } -> ErrorCampo.CONTRASENA_DEBIL
        else -> null
    }

    fun repetirContrasena(contrasena: String, repetida: String): ErrorCampo? = when {
        repetida.isEmpty() -> ErrorCampo.OBLIGATORIO
        contrasena != repetida -> ErrorCampo.CONTRASENAS_DISTINTAS
        else -> null
    }

    // Nombre de usuario: de 3 a 30 letras, números, punto o guion bajo, igual que en la API (sin tildes ni espacios)
    fun nombreUsuario(texto: String): ErrorCampo? = when {
        texto.isBlank() -> ErrorCampo.OBLIGATORIO
        !Regex("[a-z0-9._]{3,30}").matches(texto.trim().lowercase()) -> ErrorCampo.NOMBRE_USUARIO_NO_VALIDO
        else -> null
    }

    // El código de confirmación del email: 6 cifras, igual que lo genera la API
    fun codigo(texto: String): ErrorCampo? = when {
        texto.isBlank() -> ErrorCampo.OBLIGATORIO
        !Regex("[0-9]{6}").matches(texto.trim()) -> ErrorCampo.CODIGO_NO_VALIDO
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

    // Dirección del servidor. Sin cifrar (http) solo se admite dentro de la red local; fuera de ella tiene
    // que ser https, para que el token y las contraseñas no viajen sin cifrar por internet
    fun urlServidor(texto: String): ErrorCampo? {
        val url = texto.trim()
        val sinProtocolo = url.removePrefix("http://").removePrefix("https://")
        return when {
            url.isEmpty() -> ErrorCampo.OBLIGATORIO
            url == sinProtocolo || sinProtocolo.isBlank() || sinProtocolo.contains(' ') -> ErrorCampo.URL_NO_VALIDA
            url.startsWith("http://") && !esRedLocal(sinProtocolo.substringBefore('/').substringBefore(':')) -> ErrorCampo.URL_SIN_HTTPS
            else -> null
        }
    }

    // Direcciones privadas de una red local (las que no se pueden alcanzar desde internet), el propio
    // equipo y la dirección con la que el emulador de Android ve el ordenador
    fun esRedLocal(servidor: String): Boolean {
        if (servidor == "localhost") return true
        val partes = servidor.split('.').map { it.toIntOrNull() ?: return false }
        if (partes.size != 4 || partes.any { it !in 0..255 }) return false
        return partes[0] == 10 || partes[0] == 127 ||
            (partes[0] == 192 && partes[1] == 168) ||
            (partes[0] == 172 && partes[1] in 16..31)
    }

    // Lee un importe escrito por el usuario, con coma o punto decimal y como mucho dos decimales
    fun leerImporte(texto: String): Double? {
        val normalizado = texto.trim().replace(',', '.')
        if (!Regex("^\\d{1,6}(\\.\\d{1,2})?$").matches(normalizado)) return null
        return normalizado.toDoubleOrNull()
    }

    // Un importe que se puede dejar vacío (el precio máximo de un deseo): vacío no es error
    fun importeOpcional(texto: String): ErrorCampo? = if (texto.isBlank()) null else importe(texto)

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
