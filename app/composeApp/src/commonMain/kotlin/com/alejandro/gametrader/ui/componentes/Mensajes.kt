package com.alejandro.gametrader.ui.componentes

import androidx.compose.runtime.Composable
import com.alejandro.gametrader.datos.remoto.ErrorApi
import com.alejandro.gametrader.datos.remoto.ErrorServidorApagado
import com.alejandro.gametrader.datos.remoto.ErrorSinConexion
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_codigo_formato
import com.alejandro.gametrader.recursos.error_nombre_usuario_formato
import com.alejandro.gametrader.recursos.error_nombre_usuario_ocupado
import com.alejandro.gametrader.recursos.error_contrasena_corta
import com.alejandro.gametrader.recursos.error_contrasena_debil
import com.alejandro.gametrader.recursos.error_contrasenas_distintas
import com.alejandro.gametrader.recursos.error_demasiado_largo
import com.alejandro.gametrader.recursos.error_email_no_valido
import com.alejandro.gametrader.recursos.error_importe_no_positivo
import com.alejandro.gametrader.recursos.error_importe_no_valido
import com.alejandro.gametrader.recursos.error_inesperado
import com.alejandro.gametrader.recursos.error_obligatorio
import com.alejandro.gametrader.recursos.error_servidor
import com.alejandro.gametrader.recursos.error_servidor_apagado
import com.alejandro.gametrader.recursos.error_sin_conexion
import com.alejandro.gametrader.recursos.error_url_no_valida
import com.alejandro.gametrader.recursos.error_url_sin_https
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Mensaje de error para el usuario: un texto de los recursos (traducido) o, si la app no conoce
// ese caso, el mensaje que manda la API tal cual
sealed interface Mensaje {
    data class DeRecursos(val texto: StringResource) : Mensaje
    data class DeApi(val texto: String) : Mensaje
}

@Composable
fun Mensaje.texto(): String = when (this) {
    is Mensaje.DeRecursos -> stringResource(texto)
    is Mensaje.DeApi -> texto
}

// Convierte un error en un mensaje claro. Cada pantalla indica sus propios mensajes para los
// códigos HTTP que conoce (por ejemplo, 401 en el login es "Email o contraseña incorrectos")
fun Throwable.aMensaje(porCodigo: Map<Int, StringResource> = emptyMap()): Mensaje = when (this) {
    is ErrorSinConexion -> Mensaje.DeRecursos(Res.string.error_sin_conexion)
    is ErrorServidorApagado -> Mensaje.DeRecursos(Res.string.error_servidor_apagado)
    is ErrorApi -> porCodigo[estado]?.let { Mensaje.DeRecursos(it) }
        ?: if (estado >= 500) Mensaje.DeRecursos(Res.string.error_servidor) else Mensaje.DeApi(mensaje)
    else -> Mensaje.DeRecursos(Res.string.error_inesperado)
}

fun ErrorCampo.texto(): StringResource = when (this) {
    ErrorCampo.OBLIGATORIO -> Res.string.error_obligatorio
    ErrorCampo.EMAIL_NO_VALIDO -> Res.string.error_email_no_valido
    ErrorCampo.CONTRASENA_CORTA -> Res.string.error_contrasena_corta
    ErrorCampo.CONTRASENA_DEBIL -> Res.string.error_contrasena_debil
    ErrorCampo.CONTRASENAS_DISTINTAS -> Res.string.error_contrasenas_distintas
    ErrorCampo.DEMASIADO_LARGO -> Res.string.error_demasiado_largo
    ErrorCampo.URL_NO_VALIDA -> Res.string.error_url_no_valida
    ErrorCampo.URL_SIN_HTTPS -> Res.string.error_url_sin_https
    ErrorCampo.IMPORTE_NO_VALIDO -> Res.string.error_importe_no_valido
    ErrorCampo.IMPORTE_NO_POSITIVO -> Res.string.error_importe_no_positivo
    ErrorCampo.CODIGO_NO_VALIDO -> Res.string.error_codigo_formato
    ErrorCampo.NOMBRE_USUARIO_NO_VALIDO -> Res.string.error_nombre_usuario_formato
    ErrorCampo.NOMBRE_USUARIO_OCUPADO -> Res.string.error_nombre_usuario_ocupado
}
