package com.alejandro.gametrader.ui.componentes

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.ui.tema.relieve

// Aspecto de los buscadores de Inicio: una cápsula hundida en el fondo, sin borde ni relleno propio, como los demás
// campos de texto. Al escribir en ella aparece un borde fino para que se vea que está activa
@Composable
fun coloresBuscador(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = Color.Transparent,
    focusedContainerColor = Color.Transparent,
    unfocusedBorderColor = Color.Transparent,
    focusedBorderColor = MaterialTheme.colorScheme.outline,
)

@Composable
fun Modifier.huecoBuscador(): Modifier = relieve(MaterialTheme.shapes.extraLarge, distancia = 4.dp, hundimiento = { 1f })
