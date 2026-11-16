package com.alejandro.gametrader.ui.plataforma

import androidx.compose.runtime.Composable
import com.alejandro.gametrader.ui.componentes.CALIDAD_JPEG
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineEvent

// Con el sonido de Java. El clip se cierra solo al terminar
actual suspend fun reproducirSonido(bytes: ByteArray) = withContext(Dispatchers.IO) {
    val audio = AudioSystem.getAudioInputStream(BufferedInputStream(ByteArrayInputStream(bytes)))
    val clip = AudioSystem.getClip()
    clip.addLineListener { evento -> if (evento.type == LineEvent.Type.STOP) clip.close() }
    clip.open(audio)
    clip.start()
}

// Igual que en iOS, con Skia, con la que Compose también dibuja en el ordenador
actual fun girarFoto(bytes: ByteArray, grados: Int): ByteArray? {
    val imagen = try {
        Image.makeFromEncoded(bytes)
    } catch (e: IllegalArgumentException) {
        return null
    }
    val deLado = grados % 180 != 0
    val ancho = if (deLado) imagen.height else imagen.width
    val alto = if (deLado) imagen.width else imagen.height
    val superficie = Surface.makeRasterN32Premul(ancho, alto)
    superficie.canvas.apply {
        translate(ancho / 2f, alto / 2f)
        rotate(grados.toFloat())
        drawImage(imagen, -imagen.width / 2f, -imagen.height / 2f)
    }
    return superficie.makeImageSnapshot().encodeToData(EncodedImageFormat.JPEG, CALIDAD_JPEG)?.bytes
}

// En el ordenador no se usa la cámara: las fotos se eligen de los archivos
@Composable
actual fun rememberLanzadorCamara(alHacerFoto: (PlatformFile?) -> Unit): (() -> Unit)? = null

// Con ratón: el carrusel de fotos enseña flechas para pasarlas
actual val CON_RATON: Boolean = true
