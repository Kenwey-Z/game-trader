package com.alejandro.gametrader.ui.plataforma

import android.content.ClipData
import android.media.MediaPlayer
import androidx.compose.ui.platform.ClipEntry
import com.alejandro.gametrader.datos.ContextoAndroid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// En Android, MediaPlayer necesita un archivo: se escribe el sonido en la caché y se reproduce desde ahí
actual suspend fun reproducirSonido(bytes: ByteArray) {
    val archivo = withContext(Dispatchers.IO) {
        File(ContextoAndroid.aplicacion.cacheDir, "sonido.wav").apply { writeBytes(bytes) }
    }
    MediaPlayer().apply {
        setDataSource(archivo.absolutePath)
        setOnCompletionListener { it.release() }
        prepare()
        start()
    }
}

actual fun textoParaPortapapeles(texto: String): ClipEntry = ClipEntry(ClipData.newPlainText(texto, texto))
