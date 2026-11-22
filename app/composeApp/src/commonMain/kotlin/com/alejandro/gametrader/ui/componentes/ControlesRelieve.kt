package com.alejandro.gametrader.ui.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.ui.tema.LocalRelieve
import com.alejandro.gametrader.ui.tema.animarHundimiento
import com.alejandro.gametrader.ui.tema.relieve

// ---------- Más controles en relieve: sustituyen a los de Material con los mismos parámetros ----------

/**
 * Botón de texto en relieve, más compacto que [BotonRelieve] (las acciones de los diálogos, "Restablecer"...). Tiene los
 * mismos parámetros que el TextButton de Material, al que sustituye.
 */
@Composable
fun BotonTextoRelieve(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = BotonRelieve(onClick, modifier, enabled, PaddingValues(horizontal = 16.dp, vertical = 8.dp), content)

/**
 * Botón de un icono en relieve, redondo: se hunde al pulsarlo y, sin habilitar, queda plano y apagado. Tiene los mismos
 * parámetros que el IconButton de Material, al que sustituye.
 */
@Composable
fun BotonRedondoRelieve(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interaccion = remember { MutableInteractionSource() }
    val hundimiento by animarHundimiento(interaccion)
    Box(
        modifier
            .padding(4.dp)
            .size(40.dp)
            .relieve(CircleShape, distancia = if (enabled) 3.dp else 0.dp) { hundimiento }
            .clip(CircleShape)
            .clickable(interactionSource = interaccion, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.45f),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface, content = content)
    }
}

/**
 * Botón destacado (aceptar una oferta, añadir un amigo): relleno del color principal para que se vea que es la acción
 * importante, y en relieve; se hunde al pulsarlo. Tiene los mismos parámetros que el Button de Material.
 */
@Composable
fun BotonDestacadoRelieve(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val interaccion = remember { MutableInteractionSource() }
    val hundimiento by animarHundimiento(interaccion)
    CompositionLocalProvider(
        LocalContentColor provides MaterialTheme.colorScheme.onPrimary,
        LocalTextStyle provides MaterialTheme.typography.labelLarge,
    ) {
        Row(
            modifier = modifier
                .defaultMinSize(minHeight = 40.dp)
                .relieve(CircleShape, distancia = if (enabled) 4.dp else 0.dp) { hundimiento }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(interactionSource = interaccion, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                .alpha(if (enabled) 1f else 0.45f)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * Diálogo en relieve: del color del fondo, con las esquinas muy redondeadas y saliendo de la pantalla con su luz y su
 * sombra. Tiene los mismos parámetros que el AlertDialog de Material, al que sustituye.
 */
@Composable
fun DialogoRelieve(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val forma = MaterialTheme.shapes.extraLarge
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier.relieve(forma, distancia = 10.dp),
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = forma,
        containerColor = LocalRelieve.current.fondo,
        tonalElevation = 0.dp,
    )
}

/**
 * Pestañas en relieve: un carril hundido con una píldora levantada bajo la pestaña elegida, que se desliza con un muelle
 * al cambiar. Sustituye a las pestañas y a los botones segmentados de Material. [contenido] pinta cada pestaña.
 */
@Composable
fun PestanasRelieve(
    cantidad: Int,
    elegida: Int,
    alElegir: (Int) -> Unit,
    modifier: Modifier = Modifier,
    contenido: @Composable (indice: Int) -> Unit,
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .relieve(CircleShape, distancia = 4.dp, hundimiento = { 1f })
            .padding(5.dp),
    ) {
        val ancho = maxWidth / cantidad
        val posicion by animateDpAsState(ancho * elegida, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        Box(Modifier.offset(x = posicion).width(ancho).fillMaxHeight().relieve(CircleShape, distancia = 3.dp))
        Row(Modifier.fillMaxSize()) {
            repeat(cantidad) { indice ->
                val esLaElegida = indice == elegida
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(esLaElegida, interactionSource = null, indication = null, role = Role.Tab) { alElegir(indice) },
                    contentAlignment = Alignment.Center,
                ) {
                    CompositionLocalProvider(
                        LocalContentColor provides if (esLaElegida) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (esLaElegida) FontWeight.Bold else FontWeight.Normal,
                        ),
                    ) {
                        contenido(indice)
                    }
                }
            }
        }
    }
}

/**
 * Interruptor en relieve: un carril hundido y una bola levantada que se desliza con un muelle. Encendido, la bola es del
 * color principal. Sustituye al Switch de Material; lo que se pulsa es la fila entera (FilaInterruptor).
 */
@Composable
fun InterruptorRelieve(encendido: Boolean, modifier: Modifier = Modifier) {
    val desplazamiento by animateDpAsState(if (encendido) 22.dp else 0.dp, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
    val colorBola by animateColorAsState(if (encendido) MaterialTheme.colorScheme.primary else LocalRelieve.current.fondo)
    Box(
        modifier
            .size(width = 54.dp, height = 32.dp)
            .relieve(CircleShape, distancia = 3.dp, hundimiento = { 1f })
            .padding(4.dp),
    ) {
        Box(
            Modifier
                .offset(x = desplazamiento)
                .size(24.dp)
                .relieve(CircleShape, distancia = 2.dp)
                .clip(CircleShape)
                .background(colorBola),
        )
    }
}
