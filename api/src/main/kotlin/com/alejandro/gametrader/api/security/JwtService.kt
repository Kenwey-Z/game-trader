package com.alejandro.gametrader.api.security

import com.alejandro.gametrader.api.model.Usuario
import io.jsonwebtoken.JwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.nio.charset.StandardCharsets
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
    fun obtenerUsuarioId(token: String): Long? =
        try {
            Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .payload
                .subject
                ?.toLongOrNull()
        } catch (e: JwtException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
}
