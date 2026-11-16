package com.alejandro.gametrader.ui.plataforma

import androidx.compose.runtime.Composable
import io.github.vinceglb.filekit.PlatformFile

// Lo poco de la interfaz que cambia entre Android e iOS. Cada plataforma da su versión (actual)

// Reproduce un sonido corto (un archivo WAV de los recursos de la app)
expect suspend fun reproducirSonido(bytes: ByteArray)


// Gira una foto (JPEG) los grados indicados en el sentido de las agujas del reloj y la devuelve otra vez en
// JPEG. Sirve para enderezar las fotos que la cámara guarda de lado. Null si no se puede leer
expect fun girarFoto(bytes: ByteArray, grados: Int): ByteArray?

// Prepara la cámara para hacer una foto y devuelve la función que la abre. En el ordenador no hay cámara que usar
// y devuelve null: entonces las pantallas no enseñan el botón de la cámara
@Composable
expect fun rememberLanzadorCamara(alHacerFoto: (PlatformFile?) -> Unit): (() -> Unit)?

// En el ordenador la app se maneja con ratón, que no desliza las fotos como un dedo: entonces se enseñan flechas
// para pasarlas. En el móvil, false
expect val CON_RATON: Boolean
