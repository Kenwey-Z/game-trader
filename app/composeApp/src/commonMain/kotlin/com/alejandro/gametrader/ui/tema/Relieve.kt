package com.alejandro.gametrader.ui.tema

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Colores del relieve de cada modo: el fondo (del que "sale" todo), la luz que llega desde arriba a la izquierda y la
// sombra que cae abajo a la derecha
@Immutable
data class ColoresRelieve(val fondo: Color, val luz: Color, val sombra: Color)

val RelieveClaro = ColoresRelieve(fondo = FondoClaro, luz = LuzClara, sombra = SombraClara)
val RelieveOscuro = ColoresRelieve(fondo = FondoOscuro, luz = LuzOscura, sombra = SombraOscura)

// Los colores del relieve del tema actual (los pone GameTraderTema)
val LocalRelieve = staticCompositionLocalOf { RelieveClaro }

// Cuánto sale del fondo lo que está en relieve
val DISTANCIA_RELIEVE = 6.dp

/**
 * Relieve neumórfico: la pieza es del color del fondo y parece salir de él gracias a dos sombras, una clara arriba a la
 * izquierda y una oscura abajo a la derecha. Con [hundimiento] en 1, las sombras pasan a estar dentro y la pieza parece
 * hundida (un botón pulsado, un campo de texto, un chip elegido). Con [levantado] en 0 la pieza queda plana, a ras del
 * fondo (un elemento de menú sin elegir, que se levanta al pasar el ratón). Son funciones para que la animación solo
 * vuelva a pintar, sin recomponer la pantalla en cada fotograma.
 */
@Composable
fun Modifier.relieve(
    forma: Shape,
    distancia: Dp = DISTANCIA_RELIEVE,
    levantado: () -> Float = { 1f },
    hundimiento: () -> Float = { 0f },
): Modifier {
    val colores = LocalRelieve.current
    val d = with(LocalDensity.current) { distancia.toPx() }
    return this
        .dropShadow(forma) {
            radius = d * 2
            offset = Offset(-d, -d)
            color = colores.luz
            alpha = levantado() * (1f - hundimiento())
        }
        .dropShadow(forma) {
            radius = d * 2
            offset = Offset(d, d)
            color = colores.sombra
            alpha = levantado() * (1f - hundimiento())
        }
        .background(colores.fondo, forma)
        .innerShadow(forma) {
            radius = d * 1.5f
            offset = Offset(d * 0.8f, d * 0.8f)
            color = colores.sombra
            alpha = hundimiento()
        }
        .innerShadow(forma) {
            radius = d * 1.5f
            offset = Offset(-d * 0.8f, -d * 0.8f)
            color = colores.luz
            alpha = hundimiento()
        }
}

/**
 * Elemento de un menú en relieve: a ras del fondo sin elegir, levantado al pasar el ratón por encima (en el ordenador) y
 * hundido mientras está elegido o se pulsa. Lo usan el menú lateral del ordenador y las opciones de Ajustes y Perfil.
 */
@Composable
fun Modifier.relieveDeMenu(forma: Shape, interaccion: InteractionSource, elegido: Boolean): Modifier {
    val encima by interaccion.collectIsHoveredAsState()
    val levantado by animateFloatAsState(if (encima && !elegido) 1f else 0f, spring(stiffness = Spring.StiffnessMediumLow))
    val hundimiento by animarHundimiento(interaccion, activa = elegido)
    return relieve(forma, distancia = 4.dp, levantado = { maxOf(levantado, hundimiento) }, hundimiento = { hundimiento })
}

/**
 * Hundimiento animado de una pieza en relieve: 1 mientras se pulsa (o si está [activa], como un chip elegido) y 0 si no,
 * con un muelle para que el paso de una a otra se sienta físico
 */
@Composable
fun animarHundimiento(interaccion: InteractionSource, activa: Boolean = false): State<Float> {
    val pulsada by interaccion.collectIsPressedAsState()
    return animateFloatAsState(
        targetValue = if (pulsada || activa) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
    )
}

// Contraste entre dos colores según WCAG (de 1:1 a 21:1). El texto normal necesita al menos 4,5:1 para leerse bien
fun contraste(a: Color, b: Color): Float {
    val claro = maxOf(a.luminance(), b.luminance())
    val oscuro = minOf(a.luminance(), b.luminance())
    return (claro + 0.05f) / (oscuro + 0.05f)
}
