package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.ui.tema.animarHundimiento
import com.alejandro.gametrader.ui.tema.relieve
import org.jetbrains.compose.resources.stringResource

// Grupo de opciones con un título, en varias líneas si no caben. Si hay un error, se muestra debajo. Las opciones
// llevan aire entre ellas para que se vea su relieve
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GrupoChips(titulo: String, error: ErrorCampo? = null, chips: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { chips() }
        if (error != null) {
            Text(stringResource(error.texto()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

// Una opción que se puede marcar dentro de un grupo: en relieve, y hundida (y en negrita) mientras está elegida. El
// paso de una a otra se anima con un muelle
@Composable
fun Chip(texto: String, seleccionado: Boolean, alPulsar: () -> Unit) {
    val interaccion = remember { MutableInteractionSource() }
    val hundimiento by animarHundimiento(interaccion, activa = seleccionado)
    Text(
        texto,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal,
        color = if (seleccionado) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .relieve(CircleShape, distancia = 4.dp) { hundimiento }
            .clip(CircleShape)
            .selectable(seleccionado, interactionSource = interaccion, indication = null, role = Role.Checkbox, onClick = alPulsar)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
