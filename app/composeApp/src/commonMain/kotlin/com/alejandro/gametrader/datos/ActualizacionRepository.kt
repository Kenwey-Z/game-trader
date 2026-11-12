package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.modelo.Actualizacion

// Actualizaciones de la app. La API dice cuál es la última versión publicada en GitHub y da su APK
// [versionActual] se puede cambiar en las pruebas, donde no hay una app instalada de verdad
class ActualizacionRepository(
    private val api: ClienteApi,
    private val versionActual: () -> Long? = ::versionInstalada,
) {

    // La última versión, solo si es más nueva que la instalada. Null si no hay ninguna o si es iOS
    suspend fun buscar(): Actualizacion? {
        val instalada = versionActual() ?: return null
        val ultima = api.getOpcional<Actualizacion>("/api/actualizacion") ?: return null
        return ultima.takeIf { it.versionCode > instalada }
    }

    suspend fun descargar(alProgreso: (Float) -> Unit): ByteArray = api.descargar("/api/actualizacion/apk", alProgreso)
}
