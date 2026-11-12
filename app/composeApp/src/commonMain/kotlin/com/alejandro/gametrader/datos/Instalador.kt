package com.alejandro.gametrader.datos

// Actualizaciones de la app: solo en Android, que puede instalar un APK. En iOS las actualizaciones
// llegan por la App Store, así que estas funciones no hacen nada

// versionCode de la app instalada, para compararlo con el de la última versión publicada. Null en iOS
expect fun versionInstalada(): Long?

// Guarda el APK descargado y abre el instalador de Android, que pide confirmación al usuario
expect fun abrirInstalador(apk: ByteArray)
