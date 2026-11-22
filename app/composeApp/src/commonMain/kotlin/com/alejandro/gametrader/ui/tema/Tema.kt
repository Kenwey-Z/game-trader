package com.alejandro.gametrader.ui.tema

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Las tarjetas y los menús son del mismo color que el fondo (es lo que hace el neumorfismo): se separan de él con el
// relieve (Relieve.kt), no con otro color. surfaceTint transparente: Material tiñe de color las superficies elevadas, y
// la app no tiene color de acento
private val EsquemaClaro = lightColorScheme(
    primary = Negro,
    onPrimary = TarjetaClara,
    primaryContainer = GrisSuaveClaro,
    onPrimaryContainer = Negro,
    secondary = GrisTextoClaro,
    onSecondary = TarjetaClara,
    secondaryContainer = GrisSuaveClaro,
    onSecondaryContainer = Negro,
    background = FondoClaro,
    onBackground = Negro,
    surface = FondoClaro,
    onSurface = Negro,
    surfaceVariant = GrisSuaveClaro,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = FondoClaro,
    surfaceContainerLow = FondoClaro,
    surfaceContainer = FondoClaro,
    surfaceContainerHigh = GrisSuaveClaro,
    surfaceContainerHighest = GrisMarcadoClaro,
    onSurfaceVariant = GrisTextoClaro,
    outline = GrisTextoClaro,
    outlineVariant = GrisMarcadoClaro,
    error = RojoErrorClaro,
)

private val EsquemaOscuro = darkColorScheme(
    primary = BlancoTexto,
    onPrimary = FondoOscuro,
    primaryContainer = GrisSuaveOscuro,
    onPrimaryContainer = BlancoTexto,
    secondary = GrisTextoOscuro,
    onSecondary = FondoOscuro,
    secondaryContainer = GrisSuaveOscuro,
    onSecondaryContainer = BlancoTexto,
    background = FondoOscuro,
    onBackground = BlancoTexto,
    surface = FondoOscuro,
    onSurface = BlancoTexto,
    surfaceVariant = GrisSuaveOscuro,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = FondoOscuro,
    surfaceContainerLow = FondoOscuro,
    surfaceContainer = FondoOscuro,
    surfaceContainerHigh = GrisSuaveOscuro,
    surfaceContainerHighest = GrisMarcadoOscuro,
    onSurfaceVariant = GrisTextoOscuro,
    outline = GrisTextoOscuro,
    outlineVariant = GrisMarcadoOscuro,
    error = RojoErrorOscuro,
)

// Esquinas muy redondeadas en toda la app: el relieve se ve mejor en formas suaves
val FormasApp = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

// Tema propio de la app, en claro u oscuro, con los colores del relieve de cada modo
@Composable
fun GameTraderTema(
    modoOscuro: Boolean,
    contenido: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalRelieve provides if (modoOscuro) RelieveOscuro else RelieveClaro) {
        MaterialTheme(
            colorScheme = if (modoOscuro) EsquemaOscuro else EsquemaClaro,
            typography = tipografiaApp(),
            shapes = FormasApp,
            content = contenido,
        )
    }
}
