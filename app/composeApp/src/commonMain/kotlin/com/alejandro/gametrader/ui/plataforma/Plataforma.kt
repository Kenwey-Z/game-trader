package com.alejandro.gametrader.ui.plataforma

// Lo poco de la interfaz que cambia entre Android e iOS. Cada plataforma da su versión (actual)

// Reproduce un sonido corto (un archivo WAV de los recursos de la app)
expect suspend fun reproducirSonido(bytes: ByteArray)


// Gira una foto (JPEG) los grados indicados en el sentido de las agujas del reloj y la devuelve otra vez en
// JPEG. Sirve para enderezar las fotos que la cámara guarda de lado. Null si no se puede leer
expect fun girarFoto(bytes: ByteArray, grados: Int): ByteArray?
