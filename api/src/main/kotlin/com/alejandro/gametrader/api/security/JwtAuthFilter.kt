package com.alejandro.gametrader.api.security

import com.alejandro.gametrader.api.exception.EscritorErrores
import com.alejandro.gametrader.api.model.datosSancion
import com.alejandro.gametrader.api.repository.UsuarioRepository
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

// Se ejecuta en cada petición: si trae "Authorization: Bearer <token>" válido, identifica al usuario
@Component
class JwtAuthFilter(
    private val jwtService: JwtService,
    private val usuarioRepository: UsuarioRepository,
    private val escritorErrores: EscritorErrores,
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val cabecera = request.getHeader(HttpHeaders.AUTHORIZATION)

        if (cabecera != null && cabecera.startsWith("Bearer ") &&
            SecurityContextHolder.getContext().authentication == null
        ) {
            val token = jwtService.leer(cabecera.removePrefix("Bearer ").trim())
            // Un token de antes del último cierre de sesión se trata como si no hubiera token
            val usuario = token?.let { usuarioRepository.findById(it.usuarioId).orElse(null) }
                ?.takeUnless { token.revocadoPara(it) }

            // Un usuario bloqueado por el administrador deja de poder usar la API al momento, aunque
            // su token siga siendo válido. Se responde 403 para que la app le diga que está bloqueado
            if (usuario != null && usuario.estaBloqueado()) {
                escritorErrores.escribir(
                    response,
                    HttpStatus.FORBIDDEN,
                    "Tu cuenta está bloqueada. Contacta con el administrador",
                    // La app reconoce este caso por el campo "cuenta" y cierra la sesión con un aviso
                    mapOf("cuenta" to "bloqueada") + datosSancion(usuario.motivoBloqueo, usuario.bloqueadoHasta),
                )
                return
            }

            if (usuario != null) {
                val principal = UsuarioAutenticado(usuario.id!!, usuario.email, usuario.rol)
                val autenticacion = UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    listOf(SimpleGrantedAuthority("ROLE_${usuario.rol.name}")),
                )
                SecurityContextHolder.getContext().authentication = autenticacion
            }
        }

        filterChain.doFilter(request, response)
    }
}
