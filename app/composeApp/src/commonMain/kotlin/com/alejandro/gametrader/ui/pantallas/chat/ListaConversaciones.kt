package com.alejandro.gametrader.ui.pantallas.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.Conversacion
import com.alejandro.gametrader.modelo.TipoMensaje
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.chat_contraoferta_de
import com.alejandro.gametrader.recursos.chat_conversacion_nueva
import com.alejandro.gametrader.recursos.chat_no_leidos
import com.alejandro.gametrader.recursos.chat_oferta_aceptada
import com.alejandro.gametrader.recursos.chat_oferta_de
import com.alejandro.gametrader.recursos.chat_oferta_rechazada
import com.alejandro.gametrader.recursos.chat_reserva_cancelada
import com.alejandro.gametrader.recursos.chat_sin_conversaciones
import com.alejandro.gametrader.recursos.chat_sin_conversaciones_texto
import com.alejandro.gametrader.recursos.precio
import com.alejandro.gametrader.ui.componentes.Avatar
import com.alejandro.gametrader.ui.componentes.ELEVACION_TARJETA
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.ZonaRecargable
import com.alejandro.gametrader.ui.componentes.formatearFecha
import com.alejandro.gametrader.ui.componentes.formatearImporte
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Pestaña "Mensajes" del Buzón: mis conversaciones, la más reciente arriba, con los mensajes sin leer
@Composable
fun ListaConversaciones(alAbrirChat: (usuarioId: Long, nombre: String) -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { ConversacionesViewModel(contenedor.chat) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val avisos by contenedor.notificaciones.actuales.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }
    // Y en cuanto llega un mensaje nuevo, para que suba su conversación y se vea el número
    LaunchedEffect(avisos.mensajesNoLeidos) { viewModel.cargar() }

    ZonaRecargable(alRecargar = viewModel::recargar) {

    when (val carga = estado) {
        EstadoCarga.Cargando -> EstadoCargando()
        is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::cargar)
        is EstadoCarga.Contenido -> if (carga.datos.isEmpty()) {
            EstadoVacio(
                icono = Icons.Outlined.ChatBubbleOutline,
                titulo = stringResource(Res.string.chat_sin_conversaciones),
                texto = stringResource(Res.string.chat_sin_conversaciones_texto),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = espacioInferiorMenu()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(carga.datos, key = { it.id }) { conversacion ->
                    // Si llega un mensaje y la conversación sube arriba, se mueve con una animación
                    Box(Modifier.animateItem()) {
                        FilaConversacion(conversacion) { alAbrirChat(conversacion.otroUsuario.id, conversacion.otroUsuario.nombre) }
                    }
                }
            }
        }
    }
    }
}

// Una conversación: la inicial y el nombre del otro usuario, el último mensaje y, si hay, los no leídos
@Composable
private fun FilaConversacion(conversacion: Conversacion, alPulsar: () -> Unit) {
    val hayNoLeidos = conversacion.noLeidos > 0
    Card(
        onClick = alPulsar,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(ELEVACION_TARJETA),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Avatar(conversacion.otroUsuario.nombre, conversacion.otroUsuario.fotoUrl)
            Column(Modifier.weight(1f)) {
                Text(conversacion.otroUsuario.nombre, style = MaterialTheme.typography.titleMedium)
                Text(
                    vistaPrevia(conversacion),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (hayNoLeidos) FontWeight.Bold else FontWeight.Normal,
                    color = if (hayNoLeidos) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    formatearFecha(conversacion.fechaUltimoMensaje),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (hayNoLeidos) {
                    val descripcion = pluralStringResource(Res.plurals.chat_no_leidos, conversacion.noLeidos.toInt(), conversacion.noLeidos.toInt())
                    Badge { Text(conversacion.noLeidos.toString(), modifier = Modifier.padding(horizontal = 2.dp).semantics { contentDescription = descripcion }) }
                }
            }
        }
    }
}

// Texto bajo el nombre: el último mensaje o, si es un aviso de oferta, "Oferta de 40,00 €" (aceptada, rechazada, contraoferta...)
@Composable
private fun vistaPrevia(conversacion: Conversacion): String {
    val ultimo = conversacion.ultimoMensaje ?: return stringResource(Res.string.chat_conversacion_nueva)
    val tipo = conversacion.tipoUltimoMensaje ?: TipoMensaje.TEXTO
    if (tipo == TipoMensaje.TEXTO) return ultimo
    val importe = stringResource(Res.string.precio, formatearImporte(ultimo.toDoubleOrNull() ?: 0.0))
    return when (tipo) {
        TipoMensaje.OFERTA_ACEPTADA -> stringResource(Res.string.chat_oferta_aceptada, importe)
        TipoMensaje.OFERTA_RECHAZADA -> stringResource(Res.string.chat_oferta_rechazada, importe)
        TipoMensaje.CONTRAOFERTA -> stringResource(Res.string.chat_contraoferta_de, importe)
        TipoMensaje.OFERTA_CANCELADA -> stringResource(Res.string.chat_reserva_cancelada, importe)
        else -> stringResource(Res.string.chat_oferta_de, importe)
    }
}
