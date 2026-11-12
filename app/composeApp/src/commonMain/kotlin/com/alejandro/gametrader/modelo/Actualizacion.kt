package com.alejandro.gametrader.modelo

import kotlinx.serialization.Serializable

// Una versión nueva de la app, publicada en GitHub. El tamaño del APK va en bytes
@Serializable
data class Actualizacion(
    val versionCode: Long,
    val versionName: String,
    val notas: String? = null,
    val tamano: Long = 0,
)
