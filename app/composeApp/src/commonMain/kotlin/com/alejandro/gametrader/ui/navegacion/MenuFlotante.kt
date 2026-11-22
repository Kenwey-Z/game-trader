package com.alejandro.gametrader.ui.navegacion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.ui.componentes.Contador
import com.alejandro.gametrader.ui.tema.relieve
import org.jetbrains.compose.resources.stringResource

// ---------- Medidas ----------

val ALTURA_MENU = 64.dp
private val ALTURA_MENU_ENCOGIDO = 52.dp
private val MARGEN_LATERAL_MENU = 16.dp
private val MARGEN_INFERIOR_MENU = 12.dp
private val ANCHO_MAXIMO_MENU = 420.dp
private val MARGEN_PILDORA = 7.dp
private const val ESCALA_AL_PULSAR = 0.88f

// La cápsula tiene una altura fija: la etiqueta crece con la letra del sistema solo hasta este límite.
// El nombre de la sección lo sigue leyendo el lector de pantalla
private const val ESCALA_MAXIMA_ETIQUETA = 1.3f

// Desplazamiento mínimo del dedo (en píxeles) para encoger o recuperar el menú al hacer scroll
private const val UMBRAL_SCROLL = 6f

// Menú de navegación principal del móvil: una cápsula flotante en relieve con las 5 secciones. La sección activa queda
// en un hueco hundido que se desliza con un muelle al cambiar de sección
@Composable
fun MenuFlotante(
    seccionActual: Seccion?,
    encogido: Boolean,
    // Número de cosas pendientes en cada sección (por ejemplo, mensajes sin leer en el Buzón)
    contadores: Map<Seccion, Long>,
    alPulsar: (Seccion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val altura by animateDpAsState(
        targetValue = if (encogido) ALTURA_MENU_ENCOGIDO else ALTURA_MENU,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    )

    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = MARGEN_LATERAL_MENU, end = MARGEN_LATERAL_MENU, bottom = MARGEN_INFERIOR_MENU)
            .widthIn(max = ANCHO_MAXIMO_MENU)
            .fillMaxWidth()
            .height(altura)
            .relieve(CircleShape),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = MARGEN_PILDORA)) {
            val anchoBoton = maxWidth / Seccion.entries.size
            val posicionPildora by animateDpAsState(
                targetValue = anchoBoton * (seccionActual?.ordinal ?: 0),
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            )

            // Hueco hundido bajo el icono activo: se desliza con un muelle al cambiar de sección
            if (seccionActual != null) {
                Box(
                    Modifier
                        .offset(x = posicionPildora)
                        .width(anchoBoton)
                        .fillMaxHeight()
                        .padding(vertical = MARGEN_PILDORA, horizontal = 2.dp)
                        .relieve(CircleShape, distancia = 4.dp, hundimiento = { 1f }),
                )
            }

            Row(Modifier.fillMaxSize()) {
                Seccion.entries.forEach { seccion ->
                    BotonSeccion(
                        seccion = seccion,
                        activo = seccion == seccionActual,
                        mostrarEtiqueta = !encogido,
                        contador = contadores[seccion] ?: 0,
                        alPulsar = { alPulsar(seccion) },
                        modifier = Modifier.weight(1f).fillMaxHeight().testTag(etiquetaMenu(seccion)),
                    )
                }
            }
        }
    }
}

// Un botón del menú: icono relleno si está activo y de contorno si no. La etiqueta solo se ve en el activo
@Composable
private fun BotonSeccion(
    seccion: Seccion,
    activo: Boolean,
    mostrarEtiqueta: Boolean,
    contador: Long,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaccion = remember { MutableInteractionSource() }
    val pulsado by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (pulsado) ESCALA_AL_PULSAR else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    )
    val titulo = stringResource(seccion.titulo)
    val etiquetaVisible = activo && mostrarEtiqueta
    val colorContenido = if (activo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .selectable(
                selected = activo,
                onClick = alPulsar,
                role = Role.Tab,
                interactionSource = interaccion,
                indication = null,
            )
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // El punto con el número va pegado a la esquina del icono
        BadgedBox(badge = { Contador(contador) }) {
            Icon(
                imageVector = if (activo) seccion.iconoActivo else seccion.iconoInactivo,
                // Si la etiqueta no se ve, el lector de pantalla lee el nombre de la sección en el icono
                contentDescription = if (etiquetaVisible) null else titulo,
                tint = colorContenido,
                modifier = Modifier.size(24.dp),
            )
        }
        AnimatedVisibility(
            visible = etiquetaVisible,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            val densidad = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(densidad.density, densidad.fontScale.coerceAtMost(ESCALA_MAXIMA_ETIQUETA)),
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorContenido,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// Detecta el scroll de las listas: al bajar, el menú se encoge un poco; al subir, recupera su tamaño
class EncogimientoMenu : NestedScrollConnection {
    var encogido by mutableStateOf(false)
        private set

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y < -UMBRAL_SCROLL) encogido = true
        if (available.y > UMBRAL_SCROLL) encogido = false
        return Offset.Zero
    }

    // Al cambiar de pantalla, el menú vuelve a su tamaño normal
    fun restablecer() {
        encogido = false
    }
}

// Espacio que tienen que dejar al final las listas para que el menú no tape el último elemento
@Composable
fun espacioInferiorMenu(): Dp =
    if (LocalMenuLateral.current) 24.dp
    else ALTURA_MENU + MARGEN_INFERIOR_MENU + 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
