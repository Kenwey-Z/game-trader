package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.cancelar
import com.alejandro.gametrader.recursos.foto_nueva_titulo
import com.alejandro.gametrader.recursos.girar_foto
import com.alejandro.gametrader.recursos.usar_foto
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

// Botón redondo para girar una foto aún sin subir, que se pone encima de su miniatura (abajo a la derecha)
@Composable
fun BotonGirarFoto(alPulsar: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = alPulsar, modifier = modifier) {
        Icon(
            Icons.AutoMirrored.Outlined.RotateRight,
            contentDescription = stringResource(Res.string.girar_foto),
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                .padding(4.dp),
        )
    }
}

// Vista previa de una foto recién elegida, para enderezarla antes de usarla. Se usa con la foto de perfil, que
// se sube nada más elegirla. Cada toque en "Girar" la gira un cuarto de vuelta a la derecha
@Composable
fun DialogoFotoNueva(bytes: ByteArray, alUsar: (ByteArray) -> Unit, alCancelar: () -> Unit) {
    var foto by remember(bytes) { mutableStateOf(bytes) }
    var girando by remember { mutableStateOf(false) }
    val ambito = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(stringResource(Res.string.foto_nueva_titulo)) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(220.dp)) {
                    AsyncImage(
                        model = foto,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(220.dp).clip(RoundedCornerShape(12.dp)),
                    )
                }
                OutlinedButton(
                    enabled = !girando,
                    onClick = {
                        girando = true
                        ambito.launch {
                            girarFotoDerecha(foto)?.let { foto = it }
                            girando = false
                        }
                    },
                ) {
                    Icon(Icons.AutoMirrored.Outlined.RotateRight, contentDescription = null)
                    Text(stringResource(Res.string.girar_foto), modifier = Modifier.padding(start = 8.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = { alUsar(foto) }, enabled = !girando) { Text(stringResource(Res.string.usar_foto)) } },
        dismissButton = { TextButton(onClick = alCancelar) { Text(stringResource(Res.string.cancelar)) } },
    )
}
