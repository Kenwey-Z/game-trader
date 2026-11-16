package com.alejandro.gametrader.ui.plataforma

import androidx.compose.runtime.Composable
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.compose.rememberCameraPickerLauncher
import com.alejandro.gametrader.ui.componentes.CALIDAD_JPEG
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface

// Se guarda el reproductor mientras suena: si se liberase, el sonido se cortaría
private var reproductor: AVAudioPlayer? = null

@OptIn(ExperimentalForeignApi::class)
actual suspend fun reproducirSonido(bytes: ByteArray) {
    val datos = bytes.usePinned { fijado -> NSData.dataWithBytes(fijado.addressOf(0), bytes.size.toULong()) }
    reproductor = AVAudioPlayer(data = datos, error = null).apply { play() }
}

// Con Skia, la librería con la que Compose dibuja en iOS: se pinta la foto girada en una superficie nueva
// (con el ancho y el alto cambiados si el giro es de un cuarto de vuelta) y se vuelve a guardar en JPEG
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

// La cámara del móvil, con el selector de FileKit
@Composable
actual fun rememberLanzadorCamara(alHacerFoto: (PlatformFile?) -> Unit): (() -> Unit)? {
    val lanzador = rememberCameraPickerLauncher(onResult = alHacerFoto)
    return { lanzador.launch() }
}

// Con el dedo se pasan las fotos deslizando: no hacen falta flechas
actual val CON_RATON: Boolean = false
