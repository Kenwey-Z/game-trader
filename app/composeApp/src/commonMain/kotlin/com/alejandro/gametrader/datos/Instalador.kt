package com.alejandro.gametrader.datos

// Actualizaciones de la app: en Android (el APK) y en el ordenador (el instalador de Windows). En iOS las
// actualizaciones llegan por la App Store, así que estas funciones no hacen nada

// versionCode de la app instalada, para compararlo con el de la última versión publicada. Null en iOS y en la
// versión de escritorio arrancada desde Gradle, sin instalar: entonces no se buscan actualizaciones
expect fun versionInstalada(): Long?

// Guarda el archivo descargado y abre el instalador del sistema, que pide confirmación al usuario
expect fun abrirInstalador(apk: ByteArray)

// Número de versión de la app instalada ("1.3.0"), para enseñarlo al final de Ajustes. Null si no se sabe (por
// ejemplo, la versión de escritorio arrancada desde Gradle, sin instalar)
expect fun nombreVersionInstalada(): String?

// Qué archivo de actualización pide cada plataforma a la API: "android" (el APK) o "escritorio" (el instalador)
expect val PLATAFORMA_ACTUALIZACION: String
