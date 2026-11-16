package com.alejandro.gametrader.datos

import java.io.File
import kotlin.system.exitProcess

// El instalador se crea con la versión "1.3.<código>" (ver composeApp/build.gradle.kts), donde el código es el
// mismo versionCode que el del APK de esa compilación: es lo que se compara con la última versión publicada.
// Arrancada desde Gradle, sin instalar, no hay versión y no se buscan actualizaciones
actual fun versionInstalada(): Long? = nombreVersionInstalada()?.substringAfterLast('.')?.toLongOrNull()

// Guarda el instalador nuevo en la carpeta temporal, lo abre y cierra la app, para que el instalador pueda
// sustituir sus archivos. Al terminar de instalar, se abre la versión nueva desde el acceso directo
actual fun abrirInstalador(apk: ByteArray) {
    val instalador = File(System.getProperty("java.io.tmpdir"), "GameTrader-actualizacion.exe")
    instalador.writeBytes(apk)
    ProcessBuilder(instalador.absolutePath).start()
    exitProcess(0)
}

// jpackage pasa la versión del instalador a la app en esta propiedad
actual fun nombreVersionInstalada(): String? = System.getProperty("jpackage.app-version")

actual val PLATAFORMA_ACTUALIZACION: String = "escritorio"
