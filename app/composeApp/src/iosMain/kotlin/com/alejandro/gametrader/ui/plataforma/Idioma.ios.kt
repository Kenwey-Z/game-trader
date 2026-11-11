package com.alejandro.gametrader.ui.plataforma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

// En iOS, los recursos se buscan según la lista de idiomas preferidos de la app (AppleLanguages)
actual object IdiomaApp {
    private const val CLAVE_IDIOMAS = "AppleLanguages"
    private val idiomaSistema: String = NSLocale.preferredLanguages.first() as String
    private val LocalIdioma = staticCompositionLocalOf { idiomaSistema }

    @Composable
    actual infix fun provides(codigo: String?): ProvidedValue<*> {
        val preferencias = NSUserDefaults.standardUserDefaults
        if (codigo == null) preferencias.removeObjectForKey(CLAVE_IDIOMAS) else preferencias.setObject(listOf(codigo), CLAVE_IDIOMAS)
        return LocalIdioma provides (codigo ?: idiomaSistema)
    }
}

actual val REDIBUJAR_AL_CAMBIAR_IDIOMA: Boolean = true
