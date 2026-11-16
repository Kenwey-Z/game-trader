package com.alejandro.gametrader.api.service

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
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.EstadoPeticion
import com.alejandro.gametrader.api.model.PeticionDesbloqueo
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.model.datosSancion
import com.alejandro.gametrader.api.repository.PeticionDesbloqueoRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import com.alejandro.gametrader.api.security.JwtService
import com.alejandro.gametrader.api.security.LimiteIntentosLogin
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.mail.MailException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

// El código vale 15 minutos, admite 5 fallos y se puede pedir otro cada minuto
private const val MINUTOS_VALIDEZ_CODIGO = 15L
private const val MAXIMO_FALLOS_CODIGO = 5
private const val SEGUNDOS_ENTRE_ENVIOS = 60L

// Registro con confirmación del email, inicio de sesión, cambios de contraseña y de email y peticiones de desbloqueo. Las contraseñas y
// los códigos se guardan con BCrypt, y al entrar se genera el token JWT
@Service
class AuthService(
    private val usuarioRepository: UsuarioRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtService: JwtService,
    private val limiteIntentos: LimiteIntentosLogin,
    private val correo: CorreoService,
    private val peticionRepository: PeticionDesbloqueoRepository,
) {

    private val log = LoggerFactory.getLogger(javaClass)

    // SecureRandom: los códigos no se pueden adivinar a partir de los anteriores
    private val aleatorio = SecureRandom()

    // La cuenta se crea sin confirmar y se envía el código por correo. No hay token hasta confirmarla. Si el
    // correo no se puede enviar, no se crea la cuenta (la transacción se deshace) y se puede volver a intentar
    @Transactional
    fun registrar(peticion: RegistroRequest): RegistroResponse {
        val email = peticion.email!!.trim().lowercase()
        val nombreUsuario = peticion.nombreUsuario!!.trim().lowercase()
        // Si ya hay una cuenta sin confirmar con ese email (por ejemplo, el móvil se cansó de esperar y no llegó a
        // abrir la pantalla del código), se rehace con los datos nuevos en vez de dar error: así se puede volver a
        // intentar. Sin el código del correo nadie puede usarla, así que no se le quita a nadie
        val pendiente = usuarioRepository.findByEmailIgnoreCase(email)
        if (pendiente != null && !pendiente.emailConfirmado) {
            return rehacerSinConfirmar(pendiente, peticion, nombreUsuario)
        }
        // La app sabe cuál de los dos está repetido por el campo de "errores", para ponerlo debajo de su campo
        if (pendiente != null) {
            throw ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese email", mapOf("email" to "repetido"))
        }
        if (usuarioRepository.existsByNombreUsuarioIgnoreCase(nombreUsuario)) {
            throw ApiException(HttpStatus.CONFLICT, "Ese nombre de usuario ya está cogido", mapOf("nombreUsuario" to "ocupado"))
        }

        // La contraseña nunca se guarda: solo su hash BCrypt
        val usuario = usuarioRepository.save(
            Usuario(
                nombre = peticion.nombre!!.trim(),
                nombreUsuario = nombreUsuario,
                email = email,
                contrasenaHash = passwordEncoder.encode(peticion.contrasena!!),
                ciudad = peticion.ciudad?.trim()?.ifBlank { null },
                emailConfirmado = false,
            )
        )
        enviarCodigoNuevo(usuario)
        return RegistroResponse(usuario.email)
    }

    // Pone los datos nuevos en la cuenta sin confirmar. Si el último código se envió hace menos de un minuto, ese
    // sigue valiendo y no se envía otro (es lo normal cuando el primer intento se cortó a medias)
    private fun rehacerSinConfirmar(usuario: Usuario, peticion: RegistroRequest, nombreUsuario: String): RegistroResponse {
        val otro = usuarioRepository.findByNombreUsuarioIgnoreCase(nombreUsuario)
        if (otro != null && otro.id != usuario.id) {
            throw ApiException(HttpStatus.CONFLICT, "Ese nombre de usuario ya está cogido", mapOf("nombreUsuario" to "ocupado"))
        }
        usuario.nombre = peticion.nombre!!.trim()
        usuario.nombreUsuario = nombreUsuario
        usuario.contrasenaHash = passwordEncoder.encode(peticion.contrasena!!)
        usuario.ciudad = peticion.ciudad?.trim()?.ifBlank { null }
        val enviado = usuario.codigoCaduca?.minusMinutes(MINUTOS_VALIDEZ_CODIGO)
        if (enviado == null || enviado.plusSeconds(SEGUNDOS_ENTRE_ENVIOS).isBefore(LocalDateTime.now())) {
            enviarCodigoNuevo(usuario)
        }
        return RegistroResponse(usuario.email)
    }

    @Transactional(readOnly = true)
    fun login(peticion: LoginRequest): AuthResponse {
        val email = peticion.email!!.trim()
        // Tras varios fallos seguidos, el email queda bloqueado un rato (ataques de fuerza bruta)
        limiteIntentos.comprobar(email)
        val usuario = usuarioRepository.findByEmailIgnoreCase(email)

        // Mismo mensaje si falla el email o la contraseña, para no revelar qué cuentas existen
        if (usuario == null || !passwordEncoder.matches(peticion.contrasena!!, usuario.contrasenaHash)) {
            log.warn("Login fallido para {}", email)
            limiteIntentos.registrarFallo(email)
            throw ApiException(HttpStatus.UNAUTHORIZED, "Email o contraseña incorrectos")
        }
        limiteIntentos.registrarAcierto(email)
        if (!usuario.emailConfirmado) {
            // La app reconoce este caso por el campo "cuenta" y abre la pantalla del código
            throw ApiException(HttpStatus.FORBIDDEN, "Confirma tu email para entrar", mapOf("cuenta" to "sin_confirmar"))
        }
        if (usuario.estaBloqueado()) {
            throw cuentaBloqueada(usuario)
        }
        return AuthResponse(jwtService.generarToken(usuario), usuario.toResponse())
    }

    // Un usuario bloqueado pide que le desbloqueen. Demuestra que es él con su email y su contraseña (los fallos
    // cuentan para el bloqueo por intentos, como en el login). Solo puede tener una petición pendiente, y como
    // mucho una al día. Al soporte le llega un correo; el administrador la responde desde el panel
    @Transactional
    fun pedirDesbloqueo(peticion: DesbloqueoRequest) {
        val email = peticion.email!!.trim()
        limiteIntentos.comprobar(email)
        val usuario = usuarioRepository.findByEmailIgnoreCase(email)
        if (usuario == null || !passwordEncoder.matches(peticion.contrasena!!, usuario.contrasenaHash)) {
            limiteIntentos.registrarFallo(email)
            throw ApiException(HttpStatus.UNAUTHORIZED, "Email o contraseña incorrectos")
        }
        limiteIntentos.registrarAcierto(email)
        if (!usuario.estaBloqueado()) {
            throw ApiException(HttpStatus.BAD_REQUEST, "Tu cuenta no está bloqueada", mapOf("cuenta" to "no_bloqueada"))
        }
        val ultima = peticionRepository.findFirstByUsuarioIdOrderByFechaDescIdDesc(usuario.id!!)
        if (ultima?.estado == EstadoPeticion.PENDIENTE) {
            throw ApiException(HttpStatus.CONFLICT, "Ya tienes una petición pendiente", mapOf("peticion" to "pendiente"))
        }
        if (ultima != null && ultima.fecha.isAfter(LocalDateTime.now().minusDays(1))) {
            throw ApiException(HttpStatus.TOO_MANY_REQUESTS, "Solo puedes pedirlo una vez al día", mapOf("peticion" to "espera"))
        }
        val guardada = peticionRepository.save(PeticionDesbloqueo(usuario = usuario, mensaje = peticion.mensaje!!.trim()))
        // La petición ya está guardada y el administrador la verá en el panel: si el correo falla, solo se apunta
        try {
            correo.avisarPeticionDesbloqueo(guardada.id ?: 0, "@${usuario.nombreUsuario} (${usuario.email})", guardada.mensaje)
        } catch (e: MailException) {
            log.warn("No se pudo avisar al soporte de la petición de desbloqueo de {}: {}", usuario.email, e.message)
        }
    }

    // El 403 de una cuenta bloqueada lleva el motivo, hasta cuándo (si es temporal) y cómo va su última petición de
    // desbloqueo, para que la app lo explique: "peticion" (PENDIENTE o RECHAZADA) y, si se rechazó con una respuesta,
    // "respuesta"
    private fun cuentaBloqueada(usuario: Usuario): ApiException {
        val ultima = peticionRepository.findFirstByUsuarioIdOrderByFechaDescIdDesc(usuario.id!!)
            ?.takeIf { it.estado != EstadoPeticion.ACEPTADA }
        val errores = buildMap {
            put("cuenta", "bloqueada")
            putAll(datosSancion(usuario.motivoBloqueo, usuario.bloqueadoHasta))
            ultima?.let { put("peticion", it.estado.name) }
            ultima?.respuesta?.let { put("respuesta", it) }
        }
        return ApiException(HttpStatus.FORBIDDEN, "Tu cuenta está bloqueada", errores)
    }

    // Comprueba el código y, si es el bueno, confirma la cuenta y devuelve el token para entrar. Los fallos se
    // guardan aunque se responda con error (noRollbackFor), para que no se pueda probar códigos sin límite
    @Transactional(noRollbackFor = [ApiException::class])
    fun confirmarEmail(peticion: ConfirmarEmailRequest): AuthResponse {
        val usuario = usuarioRepository.findByEmailIgnoreCase(peticion.email!!.trim())
        if (usuario == null || usuario.emailConfirmado) {
            throw codigoIncorrecto()
        }
        comprobarCodigo(usuario, peticion.codigo!!)
        usuario.emailConfirmado = true
        borrarCodigo(usuario)
        return AuthResponse(jwtService.generarToken(usuario), usuario.toResponse())
    }

    // Envía un código nuevo, como mucho uno por minuto. Si el email no existe o ya está confirmado, no hace nada
    // y responde igual, para no revelar qué cuentas hay
    @Transactional
    fun reenviarCodigo(peticion: ReenviarCodigoRequest) {
        val usuario = usuarioRepository.findByEmailIgnoreCase(peticion.email!!.trim()) ?: return
        if (usuario.emailConfirmado) return
        comprobarEspera(usuario)
        enviarCodigoNuevo(usuario)
    }

    // Cambia la contraseña si la actual es correcta. Los tokens anteriores dejan de valer (se cierra la sesión
    // en los demás móviles) y se devuelve uno nuevo para seguir conectado en este
    @Transactional
    fun cambiarContrasena(usuarioId: Long, peticion: CambioContrasenaRequest): AuthResponse {
        val usuario = buscar(usuarioId)
        comprobarContrasena(usuario, peticion.contrasenaActual!!)
        usuario.contrasenaHash = passwordEncoder.encode(peticion.contrasenaNueva!!)
        usuario.tokensValidosDesde = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
        return AuthResponse(jwtService.generarToken(usuario), usuario.toResponse())
    }

    // Primer paso del cambio de email: con la contraseña actual, guarda el email nuevo como pendiente y le envía
    // un código. La cuenta sigue con el email antiguo hasta que se confirma. Volver a pedirlo envía otro código
    @Transactional
    fun pedirCambioEmail(usuarioId: Long, peticion: CambioEmailRequest) {
        val usuario = buscar(usuarioId)
        comprobarContrasena(usuario, peticion.contrasenaActual!!)
        val emailNuevo = peticion.emailNuevo!!.trim().lowercase()
        if (emailNuevo.equals(usuario.email, ignoreCase = true)) {
            throw ApiException(HttpStatus.BAD_REQUEST, "Ese ya es tu email", mapOf("emailNuevo" to "igual"))
        }
        if (usuarioRepository.existsByEmailIgnoreCase(emailNuevo)) {
            throw ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese email", mapOf("emailNuevo" to "repetido"))
        }
        comprobarEspera(usuario)
        usuario.emailPendiente = emailNuevo
        enviarCodigoNuevo(usuario, cambioEmail = true)
    }

    // Segundo paso: con el código bueno, el email nuevo pasa a ser el de la cuenta y al antiguo le llega un aviso,
    // por si no lo ha pedido su dueño. Igual que al confirmar el registro, los fallos se guardan aunque haya error
    @Transactional(noRollbackFor = [ApiException::class])
    fun confirmarCambioEmail(usuarioId: Long, peticion: ConfirmarCambioEmailRequest): UsuarioResponse {
        val usuario = buscar(usuarioId)
        val emailNuevo = usuario.emailPendiente
            ?: throw ApiException(HttpStatus.BAD_REQUEST, "No has pedido cambiar el email", mapOf("codigo" to "sin_cambio"))
        comprobarCodigo(usuario, peticion.codigo!!)
        // Alguien ha podido registrarse con ese email mientras tanto
        if (usuarioRepository.existsByEmailIgnoreCase(emailNuevo)) {
            usuario.emailPendiente = null
            borrarCodigo(usuario)
            throw ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese email", mapOf("emailNuevo" to "repetido"))
        }
        val emailAntiguo = usuario.email
        usuario.email = emailNuevo
        usuario.emailPendiente = null
        borrarCodigo(usuario)
        // El cambio ya está hecho: si el aviso no sale, se apunta en el log pero no se deshace
        try {
            correo.avisarCambioEmail(emailAntiguo, usuario.nombre, emailNuevo)
        } catch (e: MailException) {
            log.warn("No se pudo avisar del cambio de email a {}: {}", emailAntiguo, e.message)
        }
        return usuario.toResponse()
    }

    // Cierra la sesión en el servidor: todos los tokens del usuario emitidos hasta ahora dejan de valer.
    // Así, si alguien hubiera copiado el token, ya no le sirve
    @Transactional
    fun cerrarSesion(usuarioId: Long) {
        buscar(usuarioId).tokensValidosDesde = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
    }

    private fun buscar(usuarioId: Long): Usuario =
        usuarioRepository.findById(usuarioId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }

    // Comprueba la contraseña actual antes de un cambio importante. Los fallos cuentan para el bloqueo por
    // intentos, igual que en el login, para que no se pueda adivinar la contraseña desde aquí
    private fun comprobarContrasena(usuario: Usuario, contrasena: String) {
        limiteIntentos.comprobar(usuario.email)
        if (!passwordEncoder.matches(contrasena, usuario.contrasenaHash)) {
            limiteIntentos.registrarFallo(usuario.email)
            throw ApiException(
                HttpStatus.BAD_REQUEST,
                "La contraseña actual no es correcta",
                mapOf("contrasenaActual" to "La contraseña actual no es correcta"),
            )
        }
        limiteIntentos.registrarAcierto(usuario.email)
    }

    // Genera un código de 6 cifras al azar, guarda su hash con su caducidad y lo envía por correo: al email de
    // la cuenta al registrarse, o al email nuevo al cambiarlo
    private fun enviarCodigoNuevo(usuario: Usuario, cambioEmail: Boolean = false) {
        val codigo = (aleatorio.nextInt(1_000_000)).toString().padStart(6, '0')
        usuario.codigoConfirmacion = passwordEncoder.encode(codigo)
        usuario.codigoCaduca = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).plusMinutes(MINUTOS_VALIDEZ_CODIGO)
        usuario.intentosCodigo = 0
        try {
            if (cambioEmail) {
                correo.enviarCodigoCambioEmail(usuario.emailPendiente!!, usuario.nombre, codigo, MINUTOS_VALIDEZ_CODIGO)
            } else {
                correo.enviarCodigo(usuario.email, usuario.nombre, codigo, MINUTOS_VALIDEZ_CODIGO)
            }
        } catch (e: MailException) {
            throw ApiException(HttpStatus.SERVICE_UNAVAILABLE, "No se ha podido enviar el correo. Inténtalo en unos minutos", mapOf("correo" to "no_enviado"))
        }
    }

    // Como mucho un código por minuto: la hora del último envío se saca de su caducidad
    private fun comprobarEspera(usuario: Usuario) {
        val enviado = usuario.codigoCaduca?.minusMinutes(MINUTOS_VALIDEZ_CODIGO) ?: return
        if (enviado.plusSeconds(SEGUNDOS_ENTRE_ENVIOS).isAfter(LocalDateTime.now())) {
            throw ApiException(HttpStatus.TOO_MANY_REQUESTS, "Espera un minuto antes de pedir otro código", mapOf("codigo" to "espera"))
        }
    }

    // Comprueba el código guardado: que no se haya fallado demasiadas veces, que no haya caducado y que sea el
    // bueno. Cada fallo suma un intento. Vale para el registro y para el cambio de email
    private fun comprobarCodigo(usuario: Usuario, codigo: String) {
        val hash = usuario.codigoConfirmacion ?: throw codigoIncorrecto()
        if (usuario.intentosCodigo >= MAXIMO_FALLOS_CODIGO) {
            throw ApiException(HttpStatus.TOO_MANY_REQUESTS, "Has fallado demasiadas veces. Pide un código nuevo", mapOf("codigo" to "demasiados_intentos"))
        }
        if (usuario.codigoCaduca?.isBefore(LocalDateTime.now()) != false) {
            throw ApiException(HttpStatus.BAD_REQUEST, "El código ha caducado. Pide uno nuevo", mapOf("codigo" to "caducado"))
        }
        if (!passwordEncoder.matches(codigo, hash)) {
            usuario.intentosCodigo++
            throw codigoIncorrecto()
        }
    }

    private fun borrarCodigo(usuario: Usuario) {
        usuario.codigoConfirmacion = null
        usuario.codigoCaduca = null
        usuario.intentosCodigo = 0
    }

    private fun codigoIncorrecto() =
        ApiException(HttpStatus.BAD_REQUEST, "El código no es correcto", mapOf("codigo" to "incorrecto"))
}
