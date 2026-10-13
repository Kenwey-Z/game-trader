package com.alejandro.gametrader.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val EsquemaClaro = lightColorScheme(
    primary = Negro,
    onPrimary = Blanco,
    secondary = GrisTextoClaro,
    onSecondary = Blanco,
    secondaryContainer = GrisSuaveClaro,
    onSecondaryContainer = Negro,
    background = Blanco,
    onBackground = Negro,
    surface = Blanco,
    onSurface = Negro,
    surfaceContainer = GrisFondoClaro,
    onSurfaceVariant = GrisTextoClaro
)

private val EsquemaOscuro = darkColorScheme(
    primary = BlancoTexto,
    onPrimary = NegroFondo,
    secondary = GrisTextoOscuro,
    onSecondary = NegroFondo,
    secondaryContainer = GrisSuaveOscuro,
    onSecondaryContainer = BlancoTexto,
    background = NegroFondo,
    onBackground = BlancoTexto,
    surface = NegroFondo,
    onSurface = BlancoTexto,
    surfaceContainer = GrisFondoOscuro,
    onSurfaceVariant = GrisTextoOscuro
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