package com.alejandro.gametrader.ui.plataforma

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.key

// Cambia el idioma de la app sin tocar el del sistema. Los textos de composeResources se buscan en el
// idioma que da cada plataforma, así que cada una dice cómo forzarlo (expect/actual)
expect object IdiomaApp {
    // Código del idioma ("es", "gl") o null para usar el del sistema
    @Composable
    infix fun provides(codigo: String?): ProvidedValue<*>
}

// En Android basta con dar la nueva configuración para que los textos cambien solos. En iOS hay que
// volver a dibujar toda la app (key). La navegación se crea fuera (en App), así que se sigue en la misma pantalla
expect val REDIBUJAR_AL_CAMBIAR_IDIOMA: Boolean

// Envuelve la app con el idioma elegido, que se aplica al momento
@Composable
fun ConIdioma(codigo: String?, contenido: @Composable () -> Unit) {
    CompositionLocalProvider(IdiomaApp provides codigo) {
        if (REDIBUJAR_AL_CAMBIAR_IDIOMA) key(codigo) { contenido() } else contenido()
    }
}
