package com.alejandro.gametrader.ui.plataforma

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes

// Se guarda el reproductor mientras suena: si se liberase, el sonido se cortaría
private var reproductor: AVAudioPlayer? = null

@OptIn(ExperimentalForeignApi::class)
actual suspend fun reproducirSonido(bytes: ByteArray) {
    val datos = bytes.usePinned { fijado -> NSData.dataWithBytes(fijado.addressOf(0), bytes.size.toULong()) }
    reproductor = AVAudioPlayer(data = datos, error = null).apply { play() }
}
