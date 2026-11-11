package com.alejandro.gametrader.ui.tema

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

// Estilo "liquid glass" de toda la app: un fondo con degradado suave y superficies translúcidas con un
// borde fino de luz. Todo en la escala de grises del tema

// Colores del degradado de fondo, en claro y en oscuro
private val DEGRADADO_CLARO = listOf(Color(0xFFF7F7F7), Color(0xFFE6E6E6), Color(0xFFD9D9D9))
private val DEGRADADO_OSCURO = listOf(Color(0xFF1C1C1C), Color(0xFF0E0E0E), Color(0xFF050505))
private const val OPACIDAD_BORDE_CLARO = 0.75f
private const val OPACIDAD_BORDE_OSCURO = 0.12f

@Composable
fun esModoOscuro(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

// Fondo de la app: el degradado sobre el que se ven los cristales
@Composable
fun FondoCristal(modifier: Modifier = Modifier, contenido: @Composable BoxScope.() -> Unit) {
    val colores = if (esModoOscuro()) DEGRADADO_OSCURO else DEGRADADO_CLARO
    Box(modifier.fillMaxSize().background(Brush.linearGradient(colores))) { contenido() }
}

// Borde fino de luz que da a una superficie el aspecto de vidrio
@Composable
fun Modifier.bordeCristal(forma: Shape): Modifier {
    val opacidad = if (esModoOscuro()) OPACIDAD_BORDE_OSCURO else OPACIDAD_BORDE_CLARO
    return border(1.dp, Color.White.copy(alpha = opacidad), forma)
}
