package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Mensaje destacado dentro de un formulario (avisos y errores generales)
@Composable
fun Aviso(texto: String, esError: Boolean = false) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (esError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(texto, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
    }
}
