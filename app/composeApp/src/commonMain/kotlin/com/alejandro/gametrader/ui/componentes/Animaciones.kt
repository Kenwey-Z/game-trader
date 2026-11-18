package com.alejandro.gametrader.ui.componentes

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.IntOffset

// ---------- Animaciones comunes de la app: se ajustan aquí y se notan en todas las pantallas ----------

// Duración de los cambios de pantalla. Corta: la app tiene que sentirse rápida, no lenta
const val DURACION_TRANSICION = 320

// ---------- Foto compartida entre la tarjeta y el detalle ----------

// El ámbito de la transición compartida (lo pone la navegación alrededor de todas las pantallas) y el de la animación
// de la pantalla actual. Si falta alguno (por ejemplo, en una prueba o en una vista previa), no hay animación compartida
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalTransicionCompartida = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalAmbitoAnimado = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

// La foto de un anuncio "vuela" de la tarjeta al detalle al abrirlo, y vuelve al cerrarlo. Las dos fotos llevan la
// misma clave y Compose anima el paso de una a otra
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.fotoCompartida(anuncioId: Long?): Modifier {
    val transicion = LocalTransicionCompartida.current ?: return this
    val ambito = LocalAmbitoAnimado.current ?: return this
    if (anuncioId == null) return this
    return with(transicion) {
        this@fotoCompartida.sharedElement(rememberSharedContentState("foto-anuncio-$anuncioId"), ambito)
    }
}

// La primera foto de cada anuncio que se ha visto en una tarjeta. El detalle la enseña en cuanto se abre, mientras
// carga el resto: así la foto compartida tiene dónde llegar y la pantalla no empieza vacía
object FotosVistas {
    private val porAnuncio = mutableMapOf<Long, String>()

    fun guardar(anuncioId: Long, url: String?) {
        if (url != null) porAnuncio[anuncioId] = url
    }

    fun de(anuncioId: Long): String? = porAnuncio[anuncioId]
}

// ---------- Respuesta al pulsar y al pasar el ratón ----------

// Lo que se puede pulsar responde: al pulsarlo se hunde un poco, y en el ordenador, al pasar el ratón por encima,
// se levanta un poco y el puntero pasa a ser la mano. Con un muelle, para que se sienta natural
@Composable
fun Modifier.respuestaAlPulsar(interaccion: InteractionSource, alPasarEncima: Float = 1.02f): Modifier {
    val pulsado by interaccion.collectIsPressedAsState()
    val encima by interaccion.collectIsHoveredAsState()
    val escala by animateFloatAsState(
        targetValue = when {
            pulsado -> 0.97f
            encima -> alPasarEncima
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    )
    return this
        .graphicsLayer {
            scaleX = escala
            scaleY = escala
        }
        .pointerHoverIcon(PointerIcon.Hand)
}

// ---------- Cambios de pantalla ----------

// Entre secciones del menú, un fundido (son "hermanas"). Al abrir una pantalla secundaria, entra desde la derecha;
// al volver, sale por la derecha y la anterior vuelve desde la izquierda, como en cualquier app
private val curva = tween<Float>(DURACION_TRANSICION, easing = FastOutSlowInEasing)
private val curvaDesplazamiento = tween<IntOffset>(DURACION_TRANSICION, easing = FastOutSlowInEasing)

fun transicionEntrada(entreSecciones: Boolean): EnterTransition =
    if (entreSecciones) fadeIn(curva)
    else fadeIn(curva) + slideInHorizontally(curvaDesplazamiento) { ancho -> ancho / 5 }

fun transicionSalida(entreSecciones: Boolean): ExitTransition =
    if (entreSecciones) fadeOut(curva)
    else fadeOut(curva) + slideOutHorizontally(curvaDesplazamiento) { ancho -> -ancho / 10 }

fun transicionEntradaAlVolver(entreSecciones: Boolean): EnterTransition =
    if (entreSecciones) fadeIn(curva)
    else fadeIn(curva) + slideInHorizontally(curvaDesplazamiento) { ancho -> -ancho / 10 }

fun transicionSalidaAlVolver(entreSecciones: Boolean): ExitTransition =
    if (entreSecciones) fadeOut(curva)
    else fadeOut(curva) + slideOutHorizontally(curvaDesplazamiento) { ancho -> ancho / 5 }
