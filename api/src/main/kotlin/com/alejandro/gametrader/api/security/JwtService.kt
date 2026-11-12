package com.alejandro.gametrader.api.security

import com.alejandro.gametrader.api.model.Usuario
import io.jsonwebtoken.JwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.util.Date
import javax.crypto.SecretKey

// Crea y valida los tokens JWT. El token guarda el id del usuario y va firmado con la clave secreta
@Service
class JwtService(
    @Value("\${app.jwt.secret}") secreto: String,
    @param:Value("\${app.jwt.expiracion-horas}") private val expiracionHoras: Long,
) {
    private val clave: SecretKey = Keys.hmacShaKeyFor(secreto.toByteArray(StandardCharsets.UTF_8))

    fun generarToken(usuario: Usuario): String {
        val ahora = Date()
        val caducidad = Date(ahora.time + expiracionHoras * 60 * 60 * 1000)
        return Jwts.builder()
            .subject(usuario.id.toString())
            .claim("rol", usuario.rol.name)
            .issuedAt(ahora)
            .expiration(caducidad)
            .signWith(clave)
            .compact()
    }

    // Devuelve el id del usuario si el token es válido y no ha caducado; si no, null
    fun obtenerUsuarioId(token: String): Long? = leer(token)?.usuarioId

    // Lee un token válido y no caducado: de quién es y cuándo se emitió. Si no es válido, null
    fun leer(token: String): TokenLeido? =
        try {
            val datos = Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .payload
            val usuarioId = datos.subject?.toLongOrNull()
            if (usuarioId == null || datos.issuedAt == null) null else TokenLeido(usuarioId, datos.issuedAt.toInstant())
        } catch (e: JwtException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
}

// Lo que se saca de un token válido: el usuario y el momento en que se emitió
data class TokenLeido(val usuarioId: Long, val emitido: Instant)

// Un token deja de valer si se emitió antes del último cierre de sesión del usuario
fun TokenLeido.revocadoPara(usuario: Usuario): Boolean {
    val desde = usuario.tokensValidosDesde ?: return false
    return emitido.isBefore(desde.atZone(ZoneId.systemDefault()).toInstant())
}
