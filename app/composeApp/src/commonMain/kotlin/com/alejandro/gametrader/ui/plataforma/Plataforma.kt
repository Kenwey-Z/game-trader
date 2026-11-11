package com.alejandro.gametrader.ui.plataforma

import androidx.compose.ui.platform.ClipEntry

// Lo poco de la interfaz que cambia entre Android e iOS. Cada plataforma da su versión (actual)

// Reproduce un sonido corto (un archivo WAV de los recursos de la app)
expect suspend fun reproducirSonido(bytes: ByteArray)

// Prepara un texto para copiarlo al portapapeles (por ejemplo, el email del otro usuario)
expect fun textoParaPortapapeles(texto: String): ClipEntry
