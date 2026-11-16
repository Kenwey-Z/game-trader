package com.alejandro.gametrader.datos

// En el ordenador la app se actualiza instalando el instalador nuevo encima: no se busca ninguna actualización
actual fun versionInstalada(): Long? = null

actual fun abrirInstalador(apk: ByteArray) = Unit

// jpackage pasa la versión del instalador a la app en esta propiedad
actual fun nombreVersionInstalada(): String? = System.getProperty("jpackage.app-version")
