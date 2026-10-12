package com.alejandro.gametrader.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val EsquemaClaro = lightColorScheme(
    primary = Burdeos,
    onPrimary = Crema,
    secondary = Dorado,
    onSecondary = Tinta,
    secondaryContainer = DoradoSuave,
    onSecondaryContainer = Tinta,
    background = Crema,
    onBackground = Tinta,
    surface = Crema,
    onSurface = Tinta,
    surfaceContainer = CremaOscuro,
    onSurfaceVariant = Gris
)

private val EsquemaOscuro = darkColorScheme(
    primary = Rosa,
    onPrimary = Noche,
    secondary = DoradoClaro,
    onSecondary = Noche,
    secondaryContainer = DoradoProfundo,
    onSecondaryContainer = Papel,
    background = Noche,
    onBackground = Papel,
    surface = Noche,
    onSurface = Papel,
    surfaceContainer = NocheSuperficie,
    onSurfaceVariant = GrisClaro
)

@Composable
fun GameTraderTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        typography = Typography,
        content = content
    )
}