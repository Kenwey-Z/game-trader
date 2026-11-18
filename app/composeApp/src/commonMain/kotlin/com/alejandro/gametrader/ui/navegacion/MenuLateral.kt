package com.alejandro.gametrader.ui.navegacion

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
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
    Surface(
        modifier = Modifier.width(ANCHO_MENU_LATERAL).fillMaxHeight(),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 20.dp)) {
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
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            usuario?.let { yo ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = alAbrirMiPerfil)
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

@Composable
private fun ElementoMenu(
    texto: String,
    icono: @Composable () -> Unit,
    elegido: Boolean,
    contador: Long,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationDrawerItem(
        label = { Text(texto, fontWeight = if (elegido) FontWeight.Bold else FontWeight.Normal) },
        icon = icono,
        badge = { Contador(contador) },
        selected = elegido,
        onClick = alPulsar,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        modifier = modifier.fillMaxWidth().height(52.dp).padding(vertical = 2.dp).pointerHoverIcon(PointerIcon.Hand),
    )
}
