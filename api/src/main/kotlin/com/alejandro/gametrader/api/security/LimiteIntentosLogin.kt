package com.alejandro.gametrader.api.security

import com.alejandro.gametrader.api.exception.ApiException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

// Número de fallos seguidos que se permiten antes de bloquear el login de un email
const val MAXIMO_INTENTOS_LOGIN = 5

// Tiempo que el login de ese email queda bloqueado
val DURACION_BLOQUEO_LOGIN: Duration = Duration.ofMinutes(15)

// Frena los ataques de fuerza bruta: tras 5 contraseñas incorrectas seguidas para el mismo email, el login
// de ese email queda bloqueado 15 minutos aunque luego se acierte. Se guarda en memoria: si la API se
// reinicia, los contadores empiezan de cero, que para este proyecto es suficiente
@Component
class LimiteIntentosLogin {

    private val log = LoggerFactory.getLogger(javaClass)

    // Reloj de la API. Las pruebas lo sustituyen por uno fijo para no tener que esperar 15 minutos
    var reloj: Clock = Clock.systemUTC()

    private data class Intentos(val fallos: Int, val bloqueadoHasta: Instant?)

    private val intentosPorEmail = ConcurrentHashMap<String, Intentos>()

    // Se llama antes de comprobar la contraseña. Si el email está bloqueado, responde 429
    fun comprobar(email: String) {
        val bloqueadoHasta = intentosPorEmail[clave(email)]?.bloqueadoHasta ?: return
        if (Instant.now(reloj).isBefore(bloqueadoHasta)) {
            throw ApiException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Demasiados intentos fallidos. Espera unos minutos y vuelve a intentarlo",
                mapOf("cuenta" to "demasiados_intentos"),
            )
        }
        intentosPorEmail.remove(clave(email))
    }

    fun registrarFallo(email: String) {
        borrarCaducados()
        intentosPorEmail.compute(clave(email)) { _, anteriores ->
            val fallos = (anteriores?.fallos ?: 0) + 1
            if (fallos >= MAXIMO_INTENTOS_LOGIN) {
                // Queda en el log del servidor, para que el administrador vea los intentos de ataque
                log.warn("Login de {} bloqueado {} minutos tras {} intentos fallidos", clave(email), DURACION_BLOQUEO_LOGIN.toMinutes(), fallos)
                Intentos(0, Instant.now(reloj).plus(DURACION_BLOQUEO_LOGIN))
            } else {
                Intentos(fallos, null)
            }
        }
    }

    // Un login correcto pone el contador a cero
    fun registrarAcierto(email: String) {
        intentosPorEmail.remove(clave(email))
    }

    // Para que la memoria no crezca sin límite si alguien prueba muchos emails distintos
    private fun borrarCaducados() {
        if (intentosPorEmail.size < 1000) return
        val ahora = Instant.now(reloj)
        intentosPorEmail.entries.removeIf { (_, intentos) -> intentos.bloqueadoHasta?.isBefore(ahora) ?: false }
    }

    private fun clave(email: String) = email.trim().lowercase()
}
