package com.alejandro.gametrader.ui.plataforma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

// En el ordenador, los textos se buscan en el idioma por defecto de Java: se cambia ese y se vuelve a dibujar la app
actual object IdiomaApp {
    private val idiomaSistema: Locale = Locale.getDefault()
    private val LocalIdioma = staticCompositionLocalOf { idiomaSistema.toLanguageTag() }

    @Composable
    actual infix fun provides(codigo: String?): ProvidedValue<*> {
        val idioma = codigo?.let { Locale.forLanguageTag(it) } ?: idiomaSistema
        Locale.setDefault(idioma)
        return LocalIdioma provides idioma.toLanguageTag()
    }
}

actual val REDIBUJAR_AL_CAMBIAR_IDIOMA: Boolean = true
