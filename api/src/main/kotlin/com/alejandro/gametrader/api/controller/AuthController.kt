package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.AuthResponse
import com.alejandro.gametrader.api.dto.CambioContrasenaRequest
import com.alejandro.gametrader.api.dto.CambioEmailRequest
import com.alejandro.gametrader.api.dto.ConfirmarCambioEmailRequest
import com.alejandro.gametrader.api.dto.ConfirmarEmailRequest
import com.alejandro.gametrader.api.dto.DesbloqueoRequest
import com.alejandro.gametrader.api.dto.LoginRequest
import com.alejandro.gametrader.api.dto.ReenviarCodigoRequest
import com.alejandro.gametrader.api.dto.RegistroRequest
import com.alejandro.gametrader.api.dto.RegistroResponse
import com.alejandro.gametrader.api.dto.UsuarioResponse
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.AuthService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

// Registro con confirmación del email, inicio y cierre de sesión, y cambios de contraseña y de email. Son las únicas
// rutas que devuelven un token
@RestController
@RequestMapping("/api/auth")
class AuthController(private val authService: AuthService) {

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    fun registro(@Valid @RequestBody peticion: RegistroRequest): RegistroResponse = authService.registrar(peticion)

    // Confirma el email con el código que llegó por correo y devuelve el token para entrar
    @PostMapping("/confirmar")
    fun confirmar(@Valid @RequestBody peticion: ConfirmarEmailRequest): AuthResponse = authService.confirmarEmail(peticion)

    // Envía otro código (como mucho uno por minuto). Responde igual exista o no la cuenta
    @PostMapping("/reenviar-codigo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun reenviarCodigo(@Valid @RequestBody peticion: ReenviarCodigoRequest) = authService.reenviarCodigo(peticion)

    @PostMapping("/login")
    fun login(@Valid @RequestBody peticion: LoginRequest): AuthResponse = authService.login(peticion)

    // Cambia la contraseña del usuario del token y devuelve un token nuevo. Necesita token
    @PutMapping("/contrasena")
    fun cambiarContrasena(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestBody peticion: CambioContrasenaRequest,
    ): AuthResponse = authService.cambiarContrasena(usuario.id, peticion)

    // Pide cambiar el email: envía un código al email nuevo. Necesita token y la contraseña actual
    @PostMapping("/email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun pedirCambioEmail(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestBody peticion: CambioEmailRequest,
    ) = authService.pedirCambioEmail(usuario.id, peticion)

    // Confirma el email nuevo con el código y devuelve el perfil ya con él. Necesita token
    @PostMapping("/email/confirmar")
    fun confirmarCambioEmail(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestBody peticion: ConfirmarCambioEmailRequest,
    ): UsuarioResponse = authService.confirmarCambioEmail(usuario.id, peticion)

    // Un usuario bloqueado pide el desbloqueo con su email y su contraseña (no puede tener token). Pública
    @PostMapping("/desbloqueo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun pedirDesbloqueo(@Valid @RequestBody peticion: DesbloqueoRequest) = authService.pedirDesbloqueo(peticion)

    // Cierra la sesión en el servidor: el token deja de valer aunque no haya caducado. Necesita token
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(@AuthenticationPrincipal usuario: UsuarioAutenticado) = authService.cerrarSesion(usuario.id)
}
