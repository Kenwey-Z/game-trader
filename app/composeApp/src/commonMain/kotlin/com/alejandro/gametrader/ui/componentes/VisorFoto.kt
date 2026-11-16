package com.alejandro.gametrader.ui.componentes

import kotlinx.coroutines.launch
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.focusable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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

// Una sola foto a pantalla completa (por ejemplo, la de perfil)
@Composable
fun VisorFoto(url: String, alCerrar: () -> Unit) = VisorFotos(listOf(url), inicial = 0, alCerrar = alCerrar)

// Fotos a pantalla completa sobre fondo negro: se pasa de una a otra deslizando (o con flechas y con el teclado en el
// ordenador), se amplían pellizcando o
// tocando dos veces, y ampliadas se mueven con el dedo. Se cierra con la X o con el botón de volver
@Composable
fun VisorFotos(urls: List<String>, inicial: Int, alCerrar: () -> Unit) {
    val paginas = rememberPagerState(initialPage = inicial) { urls.size }
    val ambito = rememberCoroutineScope()
    // Con teclado (en el ordenador), las flechas ← y → pasan de foto
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }
    Dialog(onDismissRequest = alCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .focusRequester(foco)
                .focusable()
                .onKeyEvent { evento ->
                    val destino = when {
                        evento.type != KeyEventType.KeyDown -> null
                        evento.key == Key.DirectionLeft -> paginas.currentPage - 1
                        evento.key == Key.DirectionRight -> paginas.currentPage + 1
                        else -> null
                    }
                    if (destino == null || destino !in 0 until paginas.pageCount) return@onKeyEvent false
                    ambito.launch { paginas.animateScrollToPage(destino) }
                    true
                },
        ) {
            HorizontalPager(state = paginas, modifier = Modifier.fillMaxSize()) { pagina -> FotoAmpliable(urls[pagina]) }
            FlechasFotos(paginas)
            // Con varias fotos, cuál se está viendo ("2/5")
            if (urls.size > 1) {
                Text(
                    "${paginas.currentPage + 1}/${urls.size}",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.TopStart).safeDrawingPadding().padding(20.dp),
                )
            }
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

// Una foto con su propio zoom. Sin ampliar, el deslizamiento con un dedo no se usa aquí, para que pase al
// carrusel y se pueda cambiar de foto; con dos dedos, o ya ampliada, el gesto mueve y amplía la foto
@Composable
private fun FotoAmpliable(url: String) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var desplazamiento by remember { mutableStateOf(Offset.Zero) }
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val evento = awaitPointerEvent()
                        val cambioZoom = evento.calculateZoom()
                        if (cambioZoom != 1f || zoom > 1f) {
                            zoom = (zoom * cambioZoom).coerceIn(1f, ZOOM_MAXIMO)
                            // Sin ampliar, la foto vuelve a su sitio
                            desplazamiento = if (zoom == 1f) Offset.Zero else desplazamiento + evento.calculatePan()
                            evento.changes.forEach { it.consume() }
                        }
                    } while (evento.changes.any { it.pressed })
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
}
