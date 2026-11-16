package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.remoto.ClienteApi
import com.alejandro.gametrader.modelo.Actualizacion

// Actualizaciones de la app. La API dice cuál es la última versión publicada en GitHub y da su archivo: el APK
// en Android y el instalador de Windows en el ordenador. [versionActual] y [plataforma] se pueden cambiar en las
// pruebas, donde no hay una app instalada de verdad
class ActualizacionRepository(
    private val api: ClienteApi,
    private val versionActual: () -> Long? = ::versionInstalada,
    private val plataforma: String = PLATAFORMA_ACTUALIZACION,
) {

    // La última versión, solo si es más nueva que la instalada. Null si no hay ninguna o si es iOS
    suspend fun buscar(): Actualizacion? {
        val instalada = versionActual() ?: return null
        val ultima = api.getOpcional<Actualizacion>("/api/actualizacion?plataforma=$plataforma") ?: return null
        return ultima.takeIf { it.versionCode > instalada }
    }

    suspend fun descargar(alProgreso: (Float) -> Unit): ByteArray {
        val ruta = if (plataforma == "escritorio") "/api/actualizacion/escritorio" else "/api/actualizacion/apk"
        return api.descargar(ruta, alProgreso)
    }
}
