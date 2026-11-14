package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.cerrar
import org.jetbrains.compose.resources.stringResource

// Zoom máximo al pellizcar, y el que se aplica al tocar dos veces
private const val ZOOM_MAXIMO = 5f
private const val ZOOM_DOBLE_TOQUE = 2.5f

// Foto a pantalla completa sobre fondo negro. Se amplía pellizcando o tocando dos veces, se mueve con el dedo
// cuando está ampliada, y se cierra con la X o con el botón de volver
@Composable
fun VisorFoto(url: String, alCerrar: () -> Unit) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var desplazamiento by remember { mutableStateOf(Offset.Zero) }

    Dialog(onDismissRequest = alCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, movimiento, cambioZoom, _ ->
                            zoom = (zoom * cambioZoom).coerceIn(1f, ZOOM_MAXIMO)
                            // Sin ampliar, la foto vuelve a su sitio
                            desplazamiento = if (zoom == 1f) Offset.Zero else desplazamiento + movimiento
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = {
                            zoom = if (zoom > 1f) 1f else ZOOM_DOBLE_TOQUE
                            desplazamiento = Offset.Zero
                        })
                    }
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = desplazamiento.x
                        translationY = desplazamiento.y
                    },
            )
            IconButton(
                onClick = alCerrar,
                // Fondo oscuro para que la X se vea también sobre una foto clara ampliada
                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.5f), contentColor = Color.White),
                modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(8.dp),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.cerrar))
            }
        }
    }
}
