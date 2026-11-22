package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.ui.tema.relieve

// Mensaje destacado dentro de un formulario (avisos y errores generales): un recuadro hundido en el fondo, con el texto
// en rojo si es un error
@Composable
fun Aviso(texto: String, esError: Boolean = false) {
    Text(
        texto,
        style = MaterialTheme.typography.bodyMedium,
        color = if (esError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .relieve(MaterialTheme.shapes.medium, distancia = 4.dp, hundimiento = { 1f })
            .padding(16.dp),
    )
}
