package com.alejandro.gametrader.ui.pantallas.actualizacion

import com.alejandro.gametrader.ui.componentes.DialogoRelieve
import com.alejandro.gametrader.ui.componentes.BotonTextoRelieve
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.actualizacion_al_dia
import com.alejandro.gametrader.recursos.actualizacion_descargando
import com.alejandro.gametrader.recursos.actualizacion_disponible
import com.alejandro.gametrader.recursos.actualizacion_explicacion
import com.alejandro.gametrader.recursos.actualizacion_titulo
import com.alejandro.gametrader.recursos.actualizar
import com.alejandro.gametrader.recursos.cerrar
import com.alejandro.gametrader.recursos.mas_tarde
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

// Diálogo de las actualizaciones: la versión nueva con sus novedades y el botón "Actualizar", la barra de
// progreso mientras se descarga, un error o el aviso de que la app ya está al día
@Composable
fun DialogoActualizacion(estado: ActualizacionUiState, alActualizar: () -> Unit, alCerrar: () -> Unit) {
    val nueva = estado.disponible
    DialogoRelieve(
        onDismissRequest = alCerrar,
        icon = { Icon(Icons.Outlined.SystemUpdate, contentDescription = null) },
        title = { Text(stringResource(Res.string.actualizacion_titulo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (nueva != null) {
                    Text(stringResource(Res.string.actualizacion_disponible, nueva.versionName))
                    nueva.notas?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Text(stringResource(Res.string.actualizacion_explicacion), style = MaterialTheme.typography.bodySmall)
                } else if (estado.alDia) {
                    Text(stringResource(Res.string.actualizacion_al_dia))
                }
                if (estado.descargando) {
                    Text(stringResource(Res.string.actualizacion_descargando, "${(estado.progreso * 100).roundToInt()} %"))
                    LinearProgressIndicator(progress = { estado.progreso }, modifier = Modifier.fillMaxWidth())
                }
                estado.error?.let { Aviso(it.texto(), esError = true) }
            }
        },
        confirmButton = {
            if (nueva != null) {
                BotonTextoRelieve(onClick = alActualizar, enabled = !estado.descargando) { Text(stringResource(Res.string.actualizar)) }
            } else {
                BotonTextoRelieve(onClick = alCerrar) { Text(stringResource(Res.string.cerrar)) }
            }
        },
        dismissButton = {
            if (nueva != null) {
                BotonTextoRelieve(onClick = alCerrar, enabled = !estado.descargando) { Text(stringResource(Res.string.mas_tarde)) }
            }
        },
    )
}
