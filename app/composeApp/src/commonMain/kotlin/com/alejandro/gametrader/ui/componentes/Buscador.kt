package com.alejandro.gametrader.ui.componentes

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color

// Aspecto de los buscadores de Inicio: una cápsula rellena, sin borde, con la misma sombra suave que las
// tarjetas. Al escribir en ella aparece un borde fino para que se vea que está activa
@Composable
fun coloresBuscador(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    unfocusedBorderColor = Color.Transparent,
    focusedBorderColor = MaterialTheme.colorScheme.outline,
)

@Composable
fun Modifier.sombraBuscador(): Modifier = shadow(ELEVACION_TARJETA, MaterialTheme.shapes.extraLarge)
