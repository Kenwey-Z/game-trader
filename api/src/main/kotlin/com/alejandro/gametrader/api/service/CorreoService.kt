package com.alejandro.gametrader.api.service

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.MailException
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Service

// Envía los emails de la API desde la cuenta configurada con las variables CORREO_* del .env (Gmail o Mailpit).
// Si no se puede enviar, lanza la excepción para que quien lo llama lo trate. Los textos van en castellano y en
// gallego, igual que la app, porque la API no sabe en qué idioma la usa cada uno
@Service
class CorreoService(
    private val enviador: JavaMailSender,
    @param:Value("\${app.correo.remitente:}") private val remitente: String,
    @param:Value("\${app.correo.soporte:}") private val soporte: String,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    // Código para confirmar la cuenta recién creada
    fun enviarCodigo(destinatario: String, nombre: String, codigo: String, minutosValidez: Long) = enviar(
        destinatario,
        "Tu código de Game Trader: $codigo",
        """
            Hola, $nombre:

            Tu código para confirmar tu cuenta de Game Trader es: $codigo
            Caduca en $minutosValidez minutos. Si no has creado tú la cuenta, ignora este correo.

            ---

            Ola, $nombre:

            O teu código para confirmar a túa conta de Game Trader é: $codigo
            Caduca en $minutosValidez minutos. Se non creaches ti a conta, ignora este correo.
        """.trimIndent(),
    )

    // Código para confirmar el email nuevo. Llega al email nuevo, para comprobar que es suyo
    fun enviarCodigoCambioEmail(destinatario: String, nombre: String, codigo: String, minutosValidez: Long) = enviar(
        destinatario,
        "Tu código de Game Trader: $codigo",
        """
            Hola, $nombre:

            Has pedido usar este email en tu cuenta de Game Trader. Tu código es: $codigo
            Caduca en $minutosValidez minutos. Si no lo has pedido tú, ignora este correo.

            ---

            Ola, $nombre:

            Pediches usar este email na túa conta de Game Trader. O teu código é: $codigo
            Caduca en $minutosValidez minutos. Se non o pediches ti, ignora este correo.
        """.trimIndent(),
    )

    // Aviso al email antiguo de que la cuenta ya usa otro, por si el cambio no lo ha hecho su dueño
    fun avisarCambioEmail(destinatario: String, nombre: String, emailNuevo: String) = enviar(
        destinatario,
        "Has cambiado el email de Game Trader",
        """
            Hola, $nombre:

            Tu cuenta de Game Trader ya no usa este email: a partir de ahora usa $emailNuevo.
            Si no has sido tú, escríbenos cuanto antes a $soporte.

            ---

            Ola, $nombre:

            A túa conta de Game Trader xa non usa este email: a partir de agora usa $emailNuevo.
            Se non fuches ti, escríbenos canto antes a $soporte.
        """.trimIndent(),
    )

    // Resumen de un reporte nuevo para el buzón de soporte. Solo para el equipo, así que va en castellano; las
    // fotos y la gestión están en el panel de escritorio
    fun enviarReporte(
        id: Long,
        tipo: String,
        categoria: String,
        asunto: String,
        descripcion: String?,
        autor: String,
        sobre: String?,
        numeroFotos: Int,
    ) = enviar(
        soporte,
        "Reporte $id · $tipo · $categoria: $asunto",
        // Línea a línea, porque la descripción puede tener varias líneas y trimIndent la descolocaría
        listOf(
            "Nuevo reporte en Game Trader",
            "",
            "Número: $id",
            "Tipo: $tipo",
            "Motivo: $categoria",
            "Sobre: ${sobre ?: "-"}",
            "Enviado por: $autor",
            "Fotos: $numeroFotos",
            "",
            "Asunto: $asunto",
            "",
            descripcion ?: "(sin descripción)",
            "",
            "Se revisa en el panel de escritorio, en Tickets.",
        ).joinToString("\n"),
    )

    // Aviso al buzón de soporte de que un usuario bloqueado pide el desbloqueo. Se responde en el panel
    fun avisarPeticionDesbloqueo(id: Long, usuario: String, mensaje: String) = enviar(
        soporte,
        "Petición de desbloqueo $id: $usuario",
        listOf(
            "Un usuario bloqueado pide que le desbloqueen la cuenta.",
            "",
            "Número: $id",
            "Usuario: $usuario",
            "",
            mensaje,
            "",
            "Se responde en el panel de escritorio, en Desbloqueos.",
        ).joinToString("\n"),
    )

    private fun enviar(destinatario: String, asunto: String, texto: String) {
        val correo = SimpleMailMessage().apply {
            from = "Game Trader <$remitente>"
            setTo(destinatario)
            subject = asunto
            text = texto
        }
        try {
            enviador.send(correo)
        } catch (e: MailException) {
            log.error("No se pudo enviar el correo \"{}\" a {}: {}", asunto, destinatario, e.message)
            throw e
        }
    }
}
