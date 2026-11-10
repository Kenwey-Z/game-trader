package com.alejandro.gametrader.api.security

import com.alejandro.gametrader.api.repository.UsuarioRepository
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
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
            val usuarioId = jwtService.obtenerUsuarioId(cabecera.removePrefix("Bearer ").trim())
            val usuario = usuarioId?.let { usuarioRepository.findById(it).orElse(null) }

            // Un usuario bloqueado por el administrador deja de poder usar la API aunque tenga token
            if (usuario != null && !usuario.bloqueado) {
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
