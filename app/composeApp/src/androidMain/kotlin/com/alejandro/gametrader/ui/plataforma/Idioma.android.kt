package com.alejandro.gametrader.ui.plataforma

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

// En Android, los recursos se buscan según la configuración: se crea una con el idioma elegido
actual object IdiomaApp {
    // Idioma del sistema al arrancar, para volver a él si se elige "El del sistema"
    private val idiomaSistema: Locale = Locale.getDefault()

    @Composable
    actual infix fun provides(codigo: String?): ProvidedValue<*> {
        val idioma = codigo?.let { Locale.forLanguageTag(it) } ?: idiomaSistema
        Locale.setDefault(idioma)
        val configuracion = Configuration(LocalConfiguration.current).apply { setLocale(idioma) }
        // Los recursos de Android (por ejemplo, los diálogos del sistema) también usan el idioma elegido
        val recursos = LocalContext.current.resources
        @Suppress("DEPRECATION")
        recursos.updateConfiguration(configuracion, recursos.displayMetrics)
        return LocalConfiguration provides configuracion
    }
}

actual val REDIBUJAR_AL_CAMBIAR_IDIOMA: Boolean = false
