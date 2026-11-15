package com.alejandro.gametrader.ui.plataforma

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaPlayer
import com.alejandro.gametrader.ui.componentes.CALIDAD_JPEG
import com.alejandro.gametrader.datos.ContextoAndroid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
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

// Con Bitmap y Matrix, que son de Android
actual fun girarFoto(bytes: ByteArray, grados: Int): ByteArray? {
    val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val giro = Matrix().apply { postRotate(grados.toFloat()) }
    val girada = Bitmap.createBitmap(original, 0, 0, original.width, original.height, giro, true)
    return ByteArrayOutputStream().use { salida ->
        girada.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, salida)
        salida.toByteArray()
    }
}
