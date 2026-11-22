package com.alejandro.gametrader.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.ui.tema.animarHundimiento
import com.alejandro.gametrader.ui.tema.relieve
import kotlinx.coroutines.delay

// ---------- Piezas de la interfaz en relieve (neumorfismo). Las usan todas las pantallas ----------

/**
 * Tarjeta en relieve: sale del fondo y, si se puede pulsar, se hunde al pulsarla (con un muelle) y en el ordenador se
 * levanta un poco al pasar el ratón. Sustituye a la Card de Material en las tarjetas de la app.
 */
@Composable
fun TarjetaRelieve(
    modifier: Modifier = Modifier,
    alPulsar: (() -> Unit)? = null,
    forma: Shape = MaterialTheme.shapes.large,
    interaccion: MutableInteractionSource = remember { MutableInteractionSource() },
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val hundimiento by animarHundimiento(interaccion)
    val pulsable = if (alPulsar != null) {
        Modifier.respuestaAlPulsar(interaccion).relieve(forma) { hundimiento }.clip(forma)
            .clickable(interactionSource = interaccion, indication = null, role = Role.Button, onClick = alPulsar)
    } else {
        Modifier.relieve(forma).clip(forma)
    }
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(modifier.then(pulsable), content = contenido)
    }
}

/**
 * Botón secundario en relieve, con forma de píldora: se hunde al pulsarlo. Sin habilitar, queda plano y apagado.
 * Tiene los mismos parámetros que el OutlinedButton de Material, al que sustituye.
 */
@Composable
fun BotonRelieve(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interaccion = remember { MutableInteractionSource() }
    val hundimiento by animarHundimiento(interaccion)
    val relieve = if (enabled) Modifier.relieve(CircleShape, distancia = 4.dp) { hundimiento } else Modifier.relieve(CircleShape, distancia = 0.dp)
    CompositionLocalProvider(
        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
        LocalTextStyle provides MaterialTheme.typography.labelLarge,
    ) {
        Row(
            modifier = modifier
                .defaultMinSize(minHeight = 40.dp)
                .then(relieve)
                .clip(CircleShape)
                .clickable(interactionSource = interaccion, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                .alpha(if (enabled) 1f else 0.45f)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * Botón flotante en relieve ("Añadir juego", "Escribir reseña"...): más grande y más levantado que el resto, para que se
 * vea por encima de la lista. Tiene los mismos parámetros que el ExtendedFloatingActionButton de Material.
 */
@Composable
fun BotonFlotanteRelieve(
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaccion = remember { MutableInteractionSource() }
    val hundimiento by animarHundimiento(interaccion)
    CompositionLocalProvider(
        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
        LocalTextStyle provides MaterialTheme.typography.labelLarge,
    ) {
        Row(
            modifier = modifier
                .height(56.dp)
                .relieve(MaterialTheme.shapes.large, distancia = 8.dp) { hundimiento }
                .clip(MaterialTheme.shapes.large)
                .clickable(interactionSource = interaccion, indication = null, role = Role.Button, onClick = onClick)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            text()
        }
    }
}

/**
 * Separador entre secciones: un surco fino hundido en el fondo, en vez de una línea. Sustituye al HorizontalDivider.
 */
@Composable
fun SeparadorRelieve(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 4.dp).height(5.dp).relieve(CircleShape, distancia = 2.dp, hundimiento = { 1f }))
}

/**
 * Botón redondo de un icono en relieve (volver atrás en las barras de arriba): se hunde al pulsarlo.
 */
@Composable
fun BotonIconoRelieve(icono: ImageVector, descripcion: String?, alPulsar: () -> Unit, modifier: Modifier = Modifier) {
    val interaccion = remember { MutableInteractionSource() }
    val hundimiento by animarHundimiento(interaccion)
    Box(
        modifier
            .padding(4.dp)
            .size(40.dp)
            .relieve(CircleShape, distancia = 3.dp) { hundimiento }
            .clip(CircleShape)
            .clickable(interactionSource = interaccion, indication = null, role = Role.Button, onClick = alPulsar),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icono, contentDescription = descripcion, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
    }
}

/**
 * Entrada escalonada de los elementos de una lista: cada uno aparece subiendo un poco y con un fundido, un instante
 * después del anterior (según su [indice]), como si se fueran colocando. Solo la primera vez que se pinta.
 */
@Composable
fun Modifier.entradaEscalonada(indice: Int): Modifier {
    val progreso = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((indice % ELEMENTOS_POR_TANDA) * RETRASO_ENTRADA)
        progreso.animateTo(1f, tween(DURACION_ENTRADA, easing = FastOutSlowInEasing))
    }
    return graphicsLayer {
        alpha = progreso.value
        translationY = (1f - progreso.value) * 24.dp.toPx()
    }
}

// Los elementos entran en tandas de 6 (lo que cabe en pantalla), 45 ms uno detrás de otro
private const val ELEMENTOS_POR_TANDA = 6
private const val RETRASO_ENTRADA = 45L
private const val DURACION_ENTRADA = 380
