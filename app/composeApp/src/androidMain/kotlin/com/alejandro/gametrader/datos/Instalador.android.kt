package com.alejandro.gametrader.datos

import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File

// Carpeta (dentro de la caché de la app) donde se guarda el APK antes de instalarlo. Está declarada en
// res/xml/archivos_compartidos.xml para que el instalador de Android pueda leerla
private const val CARPETA_ACTUALIZACIONES = "actualizaciones"

actual fun versionInstalada(): Long? {
    val contexto = ContextoAndroid.aplicacion
    val info = contexto.packageManager.getPackageInfo(contexto.packageName, 0)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        info.longVersionCode
    } else {
        @Suppress("DEPRECATION")
        info.versionCode.toLong()
    }
}

actual fun abrirInstalador(apk: ByteArray) {
    val contexto = ContextoAndroid.aplicacion
    val carpeta = File(contexto.cacheDir, CARPETA_ACTUALIZACIONES).apply { mkdirs() }
    val archivo = File(carpeta, "game-trader.apk").apply { writeBytes(apk) }
    val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.archivos", archivo)
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    contexto.startActivity(intent)
}

actual fun nombreVersionInstalada(): String? {
    val contexto = ContextoAndroid.aplicacion
    return contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName
}

actual val PLATAFORMA_ACTUALIZACION: String = "android"
