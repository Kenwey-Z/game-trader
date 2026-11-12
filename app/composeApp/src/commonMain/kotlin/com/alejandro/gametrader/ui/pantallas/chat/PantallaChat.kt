package com.alejandro.gametrader.ui.pantallas.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.MensajeChat
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.chat_escribe
import com.alejandro.gametrader.recursos.chat_sin_mensajes
import com.alejandro.gametrader.recursos.chat_sin_mensajes_texto
import com.alejandro.gametrader.recursos.chat_enviar
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.formatearFecha
import com.alejandro.gametrader.ui.componentes.formatearHora
import com.alejandro.gametrader.ui.componentes.texto
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

// Chat con otro usuario: los mensajes en burbujas (los míos a la derecha) y el campo para escribir abajo.
// Mientras la pantalla está visible, pide los mensajes nuevos cada pocos segundos
@Composable
fun PantallaChat(usuarioId: Long, nombre: String, alVolver: () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "chat-$usuarioId") { ChatViewModel(usuarioId, contenedor.chat, contenedor.sesion) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    // Solo con la app en primer plano: al salir de la pantalla o minimizar la app, deja de preguntar
    val cicloDeVida = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(cicloDeVida) {
        cicloDeVida.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(INTERVALO_ACTUALIZACION_CHAT_MS)
                viewModel.traerNuevos()
            }
        }
    }

    Scaffold(topBar = { BarraSecundaria(nombre, alVolver) }) { margenes ->
        Column(Modifier.fillMaxSize().padding(margenes).imePadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (val mensajes = estado.mensajes) {
                    EstadoCarga.Cargando -> EstadoCargando()
                    is EstadoCarga.Error -> EstadoError(mensajes.mensaje, viewModel::cargar)
                    is EstadoCarga.Contenido -> if (mensajes.datos.isEmpty()) {
                        EstadoVacio(
                            icono = Icons.Outlined.ChatBubbleOutline,
                            titulo = stringResource(Res.string.chat_sin_mensajes),
                            texto = stringResource(Res.string.chat_sin_mensajes_texto, nombre),
                        )
                    } else {
                        ListaMensajes(mensajes.datos, viewModel.miId)
                    }
                }
            }
            CampoMensaje(
                texto = estado.texto,
                enviando = estado.enviando,
                error = estado.errorEnvio?.texto() ?: estado.errorTexto?.let { stringResource(it.texto()) },
                alCambiar = viewModel::cambiarTexto,
                alEnviar = viewModel::enviar,
            )
        }
    }
}

// Lista de mensajes, siempre desplazada hasta el último. Encima del primero de cada día va su fecha
@Composable
private fun ListaMensajes(mensajes: List<MensajeChat>, miId: Long?) {
    val lista = rememberLazyListState()
    LaunchedEffect(mensajes.size) { lista.animateScrollToItem(mensajes.lastIndex) }
    LazyColumn(
        state = lista,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(mensajes, key = { _, mensaje -> mensaje.id }) { indice, mensaje ->
            val diaAnterior = mensajes.getOrNull(indice - 1)?.fecha?.date
            if (diaAnterior != mensaje.fecha.date) {
                Text(
                    formatearFecha(mensaje.fecha),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    textAlign = TextAlign.Center,
                )
            }
            Burbuja(mensaje, esMio = mensaje.autorId == miId)
        }
    }
}

// Un mensaje: los míos a la derecha, en el color principal; los del otro a la izquierda, en tarjeta
@Composable
private fun Burbuja(mensaje: MensajeChat, esMio: Boolean) {
    val fondo = if (esMio) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer
    val colorTexto = if (esMio) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    // La esquina de abajo del lado de quien escribe no se redondea, como una "cola" de bocadillo
    val forma = if (esMio) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 20.dp)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (esMio) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier
                .widthIn(max = 320.dp)
                .background(fondo, forma)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(mensaje.texto, style = MaterialTheme.typography.bodyLarge, color = colorTexto)
            Text(
                formatearHora(mensaje.fecha),
                style = MaterialTheme.typography.labelSmall,
                color = colorTexto.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

// Campo para escribir y botón de enviar. Si el envío falla, el texto se queda y debajo sale el error
@Composable
private fun CampoMensaje(
    texto: String,
    enviando: Boolean,
    error: String?,
    alCambiar: (String) -> Unit,
    alEnviar: () -> Unit,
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
                onValueChange = alCambiar,
                placeholder = { Text(stringResource(Res.string.chat_escribe)) },
                maxLines = 4,
                shape = MaterialTheme.shapes.extraLarge,
                isError = error != null,
                modifier = Modifier.weight(1f),
            )
            FilledIconButton(onClick = alEnviar, enabled = texto.isNotBlank() && !enviando) {
                if (enviando) {
                    CircularProgressIndicator(Modifier.padding(10.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(Res.string.chat_enviar))
                }
            }
        }
        if (error != null) {
            Text(
                error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp),
            )
        }
    }
}
