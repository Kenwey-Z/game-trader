package com.alejandro.gametrader.ui.pantallas.perfil

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.perfil_ajustes
import com.alejandro.gametrader.recursos.perfil_cerrar_sesion
import com.alejandro.gametrader.recursos.perfil_cerrar_sesion_explicacion
import com.alejandro.gametrader.recursos.perfil_cerrar_sesion_pregunta
import com.alejandro.gametrader.recursos.perfil_editar
import com.alejandro.gametrader.recursos.perfil_sin_ciudad
import com.alejandro.gametrader.ui.componentes.DialogoConfirmacion
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import org.jetbrains.compose.resources.stringResource

// Sección Perfil: mis datos y el acceso a editar el perfil, a los ajustes y a cerrar sesión
@Composable
fun PantallaPerfil(
    alEditarPerfil: () -> Unit,
    alAbrirAjustes: () -> Unit,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { PerfilViewModel(contenedor.sesion, contenedor.usuarios) }
    val usuario by viewModel.usuario.collectAsStateWithLifecycle()
    var confirmarCierre by rememberSaveable { mutableStateOf(false) }

    val margenSuperior = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = margenSuperior + 24.dp, bottom = espacioInferiorMenu()),
    ) {
        item {
            usuario?.let { datos ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Inicial(datos.nombre)
                    Column(Modifier.weight(1f)) {
                        Text(datos.nombre, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            datos.ciudad ?: stringResource(Res.string.perfil_sin_ciudad),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            datos.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.padding(12.dp))
            HorizontalDivider()
        }
        item { OpcionPerfil(Icons.Outlined.Edit, stringResource(Res.string.perfil_editar), alEditarPerfil) }
        item { OpcionPerfil(Icons.Outlined.Settings, stringResource(Res.string.perfil_ajustes), alAbrirAjustes) }
        item {
            OpcionPerfil(Icons.AutoMirrored.Outlined.Logout, stringResource(Res.string.perfil_cerrar_sesion)) {
                confirmarCierre = true
            }
        }
    }

    if (confirmarCierre) {
        DialogoConfirmacion(
            titulo = stringResource(Res.string.perfil_cerrar_sesion_pregunta),
            texto = stringResource(Res.string.perfil_cerrar_sesion_explicacion),
            textoConfirmar = stringResource(Res.string.perfil_cerrar_sesion),
            alConfirmar = {
                confirmarCierre = false
                viewModel.cerrarSesion()
            },
            alCancelar = { confirmarCierre = false },
        )
    }
}

// Círculo con la inicial del nombre, en lugar de una foto de perfil
@Composable
fun Inicial(nombre: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Text(nombre.trim().take(1).uppercase(), style = MaterialTheme.typography.headlineMedium)
    }
}

// Fila de una opción del perfil, con su icono y una flecha
@Composable
fun OpcionPerfil(icono: ImageVector, texto: String, alPulsar: () -> Unit) {
    ListItem(
        headlineContent = { Text(texto) },
        leadingContent = { Icon(icono, contentDescription = null) },
        trailingContent = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
        modifier = Modifier.clickable(onClick = alPulsar),
    )
}
