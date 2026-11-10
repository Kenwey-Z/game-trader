package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.ErrorCampo
import org.jetbrains.compose.resources.stringResource

// Grupo de opciones con un título, en varias líneas si no caben. Si hay un error, se muestra debajo
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrupoChips(titulo: String, error: ErrorCampo? = null, chips: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
        if (error != null) {
            Text(stringResource(error.texto()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

// Una opción que se puede marcar dentro de un grupo
@Composable
fun Chip(texto: String, seleccionado: Boolean, alPulsar: () -> Unit) {
    FilterChip(selected = seleccionado, onClick = alPulsar, label = { Text(texto) })
}
