package com.alejandro.gametrader.datos

import platform.Foundation.NSBundle

// En iOS la app se actualiza desde la App Store: no se busca ninguna actualización
actual fun versionInstalada(): Long? = null

actual fun abrirInstalador(apk: ByteArray) = Unit

actual fun nombreVersionInstalada(): String? =
    NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String

// No se usa: en iOS no se buscan actualizaciones (versionInstalada es null)
actual val PLATAFORMA_ACTUALIZACION: String = "ios"
