package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.AuthResponse
import com.alejandro.gametrader.api.dto.LoginRequest
import com.alejandro.gametrader.api.dto.RegistroRequest
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.UsuarioRepository
import com.alejandro.gametrader.api.security.JwtService
import com.alejandro.gametrader.api.security.LimiteIntentosLogin
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Registro e inicio de sesión: guarda las contraseñas con BCrypt y genera el token JWT
@Service
class AuthService(
    private val usuarioRepository: UsuarioRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtService: JwtService,
    private val limiteIntentos: LimiteIntentosLogin,
) {

    @Transactional
    fun registrar(peticion: RegistroRequest): AuthResponse {
        val email = peticion.email!!.trim().lowercase()
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflicto("Ya existe una cuenta con ese email")
        }

        // La contraseña nunca se guarda: solo su hash BCrypt
        val usuario = usuarioRepository.save(
            Usuario(
                nombre = peticion.nombre!!.trim(),
                email = email,
                contrasenaHash = passwordEncoder.encode(peticion.contrasena!!),
                ciudad = peticion.ciudad?.trim()?.ifBlank { null },
            )
        )
        return AuthResponse(jwtService.generarToken(usuario), usuario.toResponse())
    }

    @Transactional(readOnly = true)
    fun login(peticion: LoginRequest): AuthResponse {
        val email = peticion.email!!.trim()
        // Tras varios fallos seguidos, el email queda bloqueado un rato (ataques de fuerza bruta)
        limiteIntentos.comprobar(email)
        val usuario = usuarioRepository.findByEmailIgnoreCase(email)

        // Mismo mensaje si falla el email o la contraseña, para no revelar qué cuentas existen
        if (usuario == null || !passwordEncoder.matches(peticion.contrasena!!, usuario.contrasenaHash)) {
            limiteIntentos.registrarFallo(email)
            throw ApiException(HttpStatus.UNAUTHORIZED, "Email o contraseña incorrectos")
        }
        limiteIntentos.registrarAcierto(email)
        if (usuario.bloqueado) {
            throw ApiException.prohibido("Tu cuenta está bloqueada. Contacta con el administrador")
        }
        return AuthResponse(jwtService.generarToken(usuario), usuario.toResponse())
    }
}
