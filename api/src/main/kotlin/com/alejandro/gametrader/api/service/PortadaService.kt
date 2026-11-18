package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.CaratulaPropuesta
import com.alejandro.gametrader.api.model.EstadoPropuesta
import com.alejandro.gametrader.api.repository.CaratulaPropuestaRepository
import com.alejandro.gametrader.api.repository.JuegoCatalogoRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile
import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

// Ancho de las carátulas del catálogo (el mismo que usa el importador de la app de gestión) y portadas que puede
// mandar un usuario al día, para que nadie llene la cola de revisión
const val ANCHO_CARATULA = 300
const val PORTADAS_AL_DIA = 5

// Portadas que suben los usuarios para los juegos del catálogo que no tienen. Quedan pendientes hasta que un
// administrador las revisa en la app de gestión: hasta entonces el juego sigue sin carátula
@Service
class PortadaService(
    private val propuestaRepository: CaratulaPropuestaRepository,
    private val juegoRepository: JuegoCatalogoRepository,
    private val usuarioRepository: UsuarioRepository,
) {

    @Transactional
    fun proponer(usuarioId: Long, juegoId: Long, archivo: MultipartFile) {
        val juego = juegoRepository.findById(juegoId).orElseThrow { ApiException.noEncontrado("Ese juego no está en el catálogo") }
        if (juego.tieneCaratula) throw ApiException.conflicto("Este juego ya tiene carátula")
        if (propuestaRepository.existsByUsuarioIdAndJuegoIdAndEstado(usuarioId, juegoId, EstadoPropuesta.PENDIENTE)) {
            throw ApiException(HttpStatus.CONFLICT, "Ya has mandado una portada para este juego", mapOf("portada" to "pendiente"))
        }
        if (propuestaRepository.countByUsuarioIdAndFechaAfter(usuarioId, LocalDateTime.now().minusDays(1)) >= PORTADAS_AL_DIA) {
            throw ApiException(HttpStatus.TOO_MANY_REQUESTS, "Has mandado muchas portadas hoy. Vuelve a intentarlo mañana")
        }
        val imagen = aJpg(leerImagen(archivo))
        val usuario = usuarioRepository.getReferenceById(usuarioId)
        propuestaRepository.save(CaratulaPropuesta(juego = juego, usuario = usuario, imagen = imagen))
    }

    // Comprueba que es una foto JPG o PNG de verdad (por sus primeros bytes, no solo por lo que dice quien la sube)
    private fun leerImagen(archivo: MultipartFile): ByteArray {
        val bytes = archivo.bytes
        val cabecera = bytes.copyOf(minOf(12, bytes.size))
        if (bytes.isEmpty() || !(esImagenDeTipo(cabecera, "jpg") || esImagenDeTipo(cabecera, "png"))) {
            throw ApiException.peticionIncorrecta("Solo se admiten fotos JPG o PNG")
        }
        return bytes
    }

    // La reduce a ANCHO_CARATULA de ancho y la guarda como JPG, igual que las carátulas importadas
    internal fun aJpg(imagen: ByteArray): ByteArray {
        val original = ImageIO.read(imagen.inputStream())
            ?: throw ApiException.peticionIncorrecta("No se puede leer la foto")
        val ancho = minOf(ANCHO_CARATULA, original.width)
        val alto = maxOf(1, Math.round(original.height * (ancho / original.width.toFloat())))
        val reducida = BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB)
        reducida.createGraphics().apply {
            setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            color = Color.WHITE
            fillRect(0, 0, ancho, alto)
            drawImage(original, 0, 0, ancho, alto, null)
            dispose()
        }
        val salida = ByteArrayOutputStream()
        val escritor = ImageIO.getImageWritersByFormatName("jpg").next()
        val parametros = escritor.defaultWriteParam.apply {
            compressionMode = ImageWriteParam.MODE_EXPLICIT
            compressionQuality = 0.85f
        }
        ImageIO.createImageOutputStream(salida).use { destino ->
            escritor.output = destino
            escritor.write(null, IIOImage(reducida, null, null), parametros)
        }
        escritor.dispose()
        return salida.toByteArray()
    }
}
