package com.alejandro.gametrader.ui.navegacion

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.Role
import com.alejandro.gametrader.ui.tema.relieve
import com.alejandro.gametrader.ui.tema.relieveDeMenu
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.Usuario
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.ajustes_titulo
import com.alejandro.gametrader.recursos.app_nombre
import com.alejandro.gametrader.recursos.icono_app
import com.alejandro.gametrader.ui.componentes.Avatar
import com.alejandro.gametrader.ui.componentes.Contador
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// Ancho del menú lateral, y ancho de ventana a partir del cual el ordenador lo usa en vez del menú flotante
val ANCHO_MENU_LATERAL = 248.dp
val ANCHO_PARA_MENU_LATERAL = 900.dp

// Si la pantalla actual se ve con el menú lateral (ordenador con la ventana ancha). Las pantallas lo usan para no
// dejar hueco abajo para el menú flotante, que entonces no está
val LocalMenuLateral = compositionLocalOf { false }

// Menú lateral del ordenador, como el de un programa de escritorio: el logo, las 5 secciones con sus contadores,
// Ajustes y, abajo, quién ha iniciado sesión (al pulsarlo se abre su perfil, desde el principio). Sustituye al menú
// flotante del móvil
@Composable
fun MenuLateral(
    seccionActual: Seccion?,
    usuario: Usuario?,
    contadores: Map<Seccion, Long>,
    enAjustes: Boolean,
    alPulsar: (Seccion) -> Unit,
    alAbrirAjustes: () -> Unit,
    alAbrirMiPerfil: () -> Unit,
) {
    // Un panel en relieve que flota separado del borde de la ventana
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            Modifier
                .width(ANCHO_MENU_LATERAL)
                .fillMaxHeight()
                .padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 6.dp)
                .relieve(RoundedCornerShape(28.dp))
                .padding(horizontal = 14.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(start = 8.dp, bottom = 28.dp),
            ) {
                Image(
                    painterResource(Res.drawable.icono_app),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
                )
                Text(
                    stringResource(Res.string.app_nombre),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            Seccion.entries.forEach { seccion ->
                val elegida = seccion == seccionActual
                ElementoMenu(
                    texto = stringResource(seccion.titulo),
                    icono = { Icon(if (elegida) seccion.iconoActivo else seccion.iconoInactivo, contentDescription = null) },
                    elegido = elegida,
                    contador = contadores[seccion] ?: 0,
                    alPulsar = { alPulsar(seccion) },
                    modifier = Modifier.testTag(etiquetaMenu(seccion)),
                )
            }

            Spacer(Modifier.weight(1f))
            ElementoMenu(
                texto = stringResource(Res.string.ajustes_titulo),
                icono = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                elegido = enAjustes,
                contador = 0,
                alPulsar = alAbrirAjustes,
                modifier = Modifier.testTag(ETIQUETA_MENU_AJUSTES),
            )
            usuario?.let { yo ->
                val interaccion = remember { MutableInteractionSource() }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .relieveDeMenu(FORMA_ELEMENTO, interaccion, elegido = false)
                        .clip(FORMA_ELEMENTO)
                        .clickable(interactionSource = interaccion, indication = null, onClick = alAbrirMiPerfil)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .padding(8.dp),
                ) {
                    Avatar(yo.nombre, yo.fotoUrl, Modifier.size(40.dp), ampliable = false)
                    Column(Modifier.weight(1f)) {
                        Text(yo.nombre, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (yo.nombreUsuario.isNotBlank()) {
                            Text(
                                "@${yo.nombreUsuario}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

// Forma de cada elemento del menú
private val FORMA_ELEMENTO = RoundedCornerShape(16.dp)

// Una sección del menú: a ras del panel, se levanta al pasar el ratón y queda hundida mientras está elegida
@Composable
private fun ElementoMenu(
    texto: String,
    icono: @Composable () -> Unit,
    elegido: Boolean,
    contador: Long,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaccion = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .relieveDeMenu(FORMA_ELEMENTO, interaccion, elegido)
            .clip(FORMA_ELEMENTO)
            .selectable(elegido, interactionSource = interaccion, indication = null, role = Role.Tab, onClick = alPulsar)
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 16.dp),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (elegido) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            icono()
            Text(texto, fontWeight = if (elegido) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
        }
        Contador(contador)
    }
}
