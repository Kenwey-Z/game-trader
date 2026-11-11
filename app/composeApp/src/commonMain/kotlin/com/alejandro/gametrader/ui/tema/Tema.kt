package com.alejandro.gametrader.ui.tema

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val EsquemaClaro = lightColorScheme(
    primary = Negro,
    onPrimary = Blanco,
    primaryContainer = GrisSuaveClaro,
    onPrimaryContainer = Negro,
    secondary = GrisTextoClaro,
    onSecondary = Blanco,
    secondaryContainer = GrisSuaveClaro,
    onSecondaryContainer = Negro,
    background = Blanco,
    onBackground = Negro,
    surface = Blanco,
    onSurface = Negro,
    surfaceVariant = GrisFondoClaro,
    surfaceContainer = GrisFondoClaro,
    surfaceContainerHigh = GrisSuaveClaro,
    onSurfaceVariant = GrisTextoClaro,
    outline = GrisTextoClaro,
    outlineVariant = GrisSuaveClaro,
    error = RojoErrorClaro,
)

private val EsquemaOscuro = darkColorScheme(
    primary = BlancoTexto,
    onPrimary = NegroFondo,
    primaryContainer = GrisSuaveOscuro,
    onPrimaryContainer = BlancoTexto,
    secondary = GrisTextoOscuro,
    onSecondary = NegroFondo,
    secondaryContainer = GrisSuaveOscuro,
    onSecondaryContainer = BlancoTexto,
    background = NegroFondo,
    onBackground = BlancoTexto,
    surface = NegroFondo,
    onSurface = BlancoTexto,
    surfaceVariant = GrisFondoOscuro,
    surfaceContainer = GrisFondoOscuro,
    surfaceContainerHigh = GrisSuaveOscuro,
    onSurfaceVariant = GrisTextoOscuro,
    outline = GrisTextoOscuro,
    outlineVariant = GrisSuaveOscuro,
    error = RojoErrorOscuro,
)

// Tema propio de la app, en claro u oscuro
@Composable
fun GameTraderTema(
    modoOscuro: Boolean,
    contenido: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (modoOscuro) EsquemaOscuro else EsquemaClaro,
        typography = Tipografia,
        content = contenido,
    )
}
