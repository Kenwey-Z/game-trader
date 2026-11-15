package com.alejandro.gametrader.api.service

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.MailException
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Service

// Envía los emails de la API (por ahora, solo el código para confirmar la cuenta) desde la cuenta de Gmail
// configurada en spring.mail. Si no se puede enviar, lanza la excepción para que quien lo llama lo trate
@Service
class CorreoService(
    private val enviador: JavaMailSender,
    @param:Value("\${spring.mail.username:}") private val remitente: String,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    // En castellano y en gallego, igual que la app, porque la API no sabe en qué idioma la usa cada uno
    fun enviarCodigo(destinatario: String, nombre: String, codigo: String, minutosValidez: Long) {
        val correo = SimpleMailMessage().apply {
            from = "Game Trader <$remitente>"
            setTo(destinatario)
            subject = "Tu código de Game Trader: $codigo"
            text = """
                Hola, $nombre:

                Tu código para confirmar tu cuenta de Game Trader es: $codigo
                Caduca en $minutosValidez minutos. Si no has creado tú la cuenta, ignora este correo.

                ---

                Ola, $nombre:

                O teu código para confirmar a túa conta de Game Trader é: $codigo
                Caduca en $minutosValidez minutos. Se non creaches ti a conta, ignora este correo.
            """.trimIndent()
        }
        try {
            enviador.send(correo)
        } catch (e: MailException) {
            log.error("No se pudo enviar el código de confirmación a {}: {}", destinatario, e.message)
            throw e
        }
    }
}
