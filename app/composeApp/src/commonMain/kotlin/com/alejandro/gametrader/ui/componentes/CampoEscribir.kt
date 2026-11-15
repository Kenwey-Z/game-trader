package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Barra de abajo para escribir y enviar, la del chat y la de los comentarios. Si el envío falla, el texto
// se queda y debajo sale el error
@Composable
fun CampoEscribir(
    texto: String,
    textoVacio: String,
    descripcionEnviar: String,
    enviando: Boolean,
    error: String?,
    alCambiar: (String) -> Unit,
    alEnviar: () -> Unit,
    // Longitud máxima del texto: no se deja escribir más, y debajo se ve el contador
    maximo: Int,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = texto,
                onValueChange = { alCambiar(it.take(maximo)) },
                placeholder = { Text(textoVacio) },
                maxLines = 4,
                shape = MaterialTheme.shapes.extraLarge,
                isError = error != null,
                modifier = Modifier.weight(1f),
            )
            FilledIconButton(onClick = alEnviar, enabled = texto.isNotBlank() && !enviando) {
                if (enviando) {
                    CircularProgressIndicator(Modifier.padding(10.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = descripcionEnviar)
                }
            }
        }
        // El error a la izquierda y, en cuanto se empieza a escribir, el contador a la derecha
        if (error != null || texto.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 64.dp, top = 4.dp)) {
                Text(
                    error.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                ContadorCaracteres(texto.length, maximo)
            }
        }
    }
}
