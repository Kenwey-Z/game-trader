package com.alejandro.gametrader.ui.plataforma

// Lo poco de la interfaz que cambia entre Android e iOS. Cada plataforma da su versión (actual)

// Reproduce un sonido corto (un archivo WAV de los recursos de la app)
expect suspend fun reproducirSonido(bytes: ByteArray)

