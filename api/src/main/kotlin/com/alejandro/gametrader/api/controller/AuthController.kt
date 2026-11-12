package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.AuthResponse
import com.alejandro.gametrader.api.dto.LoginRequest
import com.alejandro.gametrader.api.dto.RegistroRequest
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.AuthService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

// Registro, inicio y cierre de sesión. Registro e inicio son las dos únicas rutas que devuelven un token
@RestController
@RequestMapping("/api/auth")
class AuthController(private val authService: AuthService) {

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    fun registro(@Valid @RequestBody peticion: RegistroRequest): AuthResponse = authService.registrar(peticion)

    @PostMapping("/login")
    fun login(@Valid @RequestBody peticion: LoginRequest): AuthResponse = authService.login(peticion)

    // Cierra la sesión en el servidor: el token deja de valer aunque no haya caducado. Necesita token
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(@AuthenticationPrincipal usuario: UsuarioAutenticado) = authService.cerrarSesion(usuario.id)
}
