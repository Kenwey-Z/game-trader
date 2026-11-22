package com.alejandro.gametrader.ui.pantallas.chat

import com.alejandro.gametrader.ui.componentes.BotonRelieve
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.EstadoOferta
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.MensajeChat
import com.alejandro.gametrader.modelo.Oferta
import com.alejandro.gametrader.modelo.OrigenOferta
import com.alejandro.gametrader.modelo.TipoMensaje
import com.alejandro.gametrader.modelo.meTocaResponder
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.aceptar_contraoferta_explicacion
import com.alejandro.gametrader.recursos.aceptar_oferta_explicacion
import com.alejandro.gametrader.recursos.aceptar_oferta_pregunta
import com.alejandro.gametrader.recursos.boton_aceptar
import com.alejandro.gametrader.recursos.boton_contraofertar
import com.alejandro.gametrader.recursos.boton_enviar_contraoferta
import com.alejandro.gametrader.recursos.boton_rechazar
import com.alejandro.gametrader.recursos.chat_contraoferta
import com.alejandro.gametrader.recursos.chat_enviar
import com.alejandro.gametrader.recursos.chat_escribe
import com.alejandro.gametrader.recursos.chat_oferta
import com.alejandro.gametrader.recursos.chat_oferta_aceptada
import com.alejandro.gametrader.recursos.chat_oferta_rechazada
import com.alejandro.gametrader.recursos.chat_precio_pedido
import com.alejandro.gametrader.recursos.chat_reserva_cancelada
import com.alejandro.gametrader.recursos.chat_sin_mensajes
import com.alejandro.gametrader.recursos.chat_sin_mensajes_texto
import com.alejandro.gametrader.recursos.contraoferta_explicacion
import com.alejandro.gametrader.recursos.contraoferta_titulo
import com.alejandro.gametrader.recursos.precio
import com.alejandro.gametrader.recursos.rechazar_oferta_pregunta
import com.alejandro.gametrader.recursos.ver_perfil
import com.alejandro.gametrader.ui.componentes.Avatar
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.CampoEscribir
import com.alejandro.gametrader.ui.componentes.DialogoConfirmacion
import com.alejandro.gametrader.ui.componentes.DialogoOferta
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.formatearFecha
import com.alejandro.gametrader.ui.componentes.formatearHora
import com.alejandro.gametrader.ui.componentes.formatearImporte
import com.alejandro.gametrader.ui.componentes.texto
import com.alejandro.gametrader.ui.plataforma.reproducirSonido
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.stringResource

// Chat con otro usuario: los mensajes en burbujas (los míos a la derecha) y el campo para escribir abajo.
// Mientras la pantalla está visible, pide los mensajes nuevos cada pocos segundos
@OptIn(ExperimentalResourceApi::class)
@Composable
fun PantallaChat(usuarioId: Long, nombre: String, alVolver: () -> Unit, alAbrirPerfil: (Long) -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "chat-$usuarioId") {
        ChatViewModel(usuarioId, contenedor.chat, contenedor.ofertas, contenedor.sesion)
    }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    // Al aceptar una oferta suena el sonido de la app, igual que en el Buzón
    LaunchedEffect(Unit) {
        viewModel.ofertaAceptada.collect { reproducirSonido(Res.readBytes("files/oferta_aceptada.wav")) }
    }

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

    // Arriba, la foto y el nombre del otro usuario: al tocarlos se abre su perfil (y desde ahí, su foto en grande)
    val cabecera: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClickLabel = stringResource(Res.string.ver_perfil)) { alAbrirPerfil(usuarioId) },
        ) {
            Avatar(nombre, estado.otroUsuario?.fotoUrl, Modifier.size(36.dp), ampliable = false)
            Text(nombre)
        }
    }
    Scaffold(topBar = { BarraSecundaria(nombre, alVolver, cabecera = cabecera) }) { margenes ->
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
                        ListaMensajes(mensajes.datos, viewModel.miId, estado.respondiendo, viewModel::aceptar, viewModel::rechazar, viewModel::abrirContraoferta)
                    }
                }
            }
            estado.errorOferta?.let { Box(Modifier.padding(horizontal = 16.dp)) { Aviso(it.texto(), esError = true) } }
            estado.contraofertando?.let { oferta ->
                DialogoOferta(
                    explicacion = stringResource(Res.string.contraoferta_explicacion, formatearImporte(oferta.importe)),
                    enviando = estado.respondiendo != null,
                    error = estado.errorContraoferta,
                    alEnviar = viewModel::contraofertar,
                    alCancelar = viewModel::cerrarContraoferta,
                    titulo = stringResource(Res.string.contraoferta_titulo),
                    textoEnviar = stringResource(Res.string.boton_enviar_contraoferta),
                )
            }
            CampoEscribir(
                texto = estado.texto,
                textoVacio = stringResource(Res.string.chat_escribe),
                descripcionEnviar = stringResource(Res.string.chat_enviar),
                enviando = estado.enviando,
                error = estado.errorEnvio?.texto() ?: estado.errorTexto?.let { stringResource(it.texto()) },
                alCambiar = viewModel::cambiarTexto,
                alEnviar = viewModel::enviar,
                maximo = Limites.MENSAJE,
            )
        }
    }
}

// Lista de mensajes, siempre desplazada hasta el último. Encima del primero de cada día va su fecha.
// Los textos van en burbujas, las ofertas en tarjetas y sus respuestas como avisos en el centro
@Composable
private fun ListaMensajes(
    mensajes: List<MensajeChat>,
    miId: Long?,
    respondiendo: Long?,
    alAceptar: (Oferta) -> Unit,
    alRechazar: (Oferta) -> Unit,
    alContraofertar: (Oferta) -> Unit,
) {
    val lista = rememberLazyListState()
    LaunchedEffect(mensajes.size) { lista.animateScrollToItem(mensajes.lastIndex) }
    LazyColumn(
        state = lista,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(mensajes, key = { _, mensaje -> mensaje.id }) { indice, mensaje ->
            // Los mensajes nuevos aparecen con una animación, en vez de saltar de golpe
            Column(Modifier.fillMaxWidth().animateItem()) {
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
                val esMio = mensaje.autorId == miId
                when (mensaje.tipo) {
                    TipoMensaje.TEXTO -> Burbuja(mensaje, esMio)
                    TipoMensaje.OFERTA, TipoMensaje.CONTRAOFERTA ->
                        TarjetaOfertaChat(mensaje, esMio, miId, respondiendo, alAceptar, alRechazar, alContraofertar)
                    TipoMensaje.OFERTA_ACEPTADA, TipoMensaje.OFERTA_RECHAZADA, TipoMensaje.OFERTA_CANCELADA -> AvisoOferta(mensaje)
                }
            }
        }
    }
}

// Importe de un aviso de oferta: el de ese paso, que la API guarda en el texto (la oferta, la contraoferta...)
private fun MensajeChat.importe(): Double = texto.toDoubleOrNull() ?: oferta?.importe ?: 0.0

// Una oferta o una contraoferta en el chat, del lado de quien la hace. Si me toca responder, la puedo
// aceptar o rechazar desde aquí (con confirmación, igual que en el Buzón); a una oferta, también contraofertar
@Composable
private fun TarjetaOfertaChat(
    mensaje: MensajeChat,
    esMio: Boolean,
    miId: Long?,
    respondiendo: Long?,
    alAceptar: (Oferta) -> Unit,
    alRechazar: (Oferta) -> Unit,
    alContraofertar: (Oferta) -> Unit,
) {
    val oferta = mensaje.oferta
    val esContraoferta = mensaje.tipo == TipoMensaje.CONTRAOFERTA
    // A una oferta responde el vendedor, y a una contraoferta el comprador
    val meToca = oferta != null && (if (esContraoferta) oferta.estado == EstadoOferta.CONTRAOFERTA else oferta.estado == EstadoOferta.PENDIENTE) &&
        oferta.meTocaResponder(miId)
    var confirmar by rememberSaveable { mutableStateOf<EstadoOferta?>(null) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (esMio) Arrangement.End else Arrangement.Start) {
        Card(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        stringResource(if (esContraoferta) Res.string.chat_contraoferta else Res.string.chat_oferta).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 6.dp).weight(1f),
                    )
                    if (oferta != null) {
                        Text(
                            stringResource(oferta.estado.texto()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (oferta != null) Text(oferta.titulo, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(Res.string.precio, formatearImporte(mensaje.importe())),
                    style = MaterialTheme.typography.headlineSmall,
                )
                oferta?.precioAnuncio?.let {
                    Text(
                        stringResource(Res.string.chat_precio_pedido, formatearImporte(it)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (meToca && oferta != null) {
                    val ocupado = respondiendo == oferta.id
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        BotonRelieve(onClick = { confirmar = EstadoOferta.RECHAZADA }, enabled = !ocupado, modifier = Modifier.weight(1f)) {
                            Text(stringResource(Res.string.boton_rechazar))
                        }
                        Button(onClick = { confirmar = EstadoOferta.ACEPTADA }, enabled = !ocupado, modifier = Modifier.weight(1f)) {
                            Text(stringResource(Res.string.boton_aceptar))
                        }
                    }
                    if (!esContraoferta) {
                        BotonRelieve(onClick = { alContraofertar(oferta) }, enabled = !ocupado, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(Res.string.boton_contraofertar))
                        }
                    }
                }
                Text(
                    formatearHora(mensaje.fecha),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End),
                )
            }
        }
    }

    if (oferta == null) return
    when (confirmar) {
        EstadoOferta.ACEPTADA -> DialogoConfirmacion(
            titulo = stringResource(Res.string.aceptar_oferta_pregunta),
            // Solo en los anuncios se reserva y se rechazan las demás; en la biblioteca no cambia nada más
            texto = when {
                esContraoferta -> stringResource(Res.string.aceptar_contraoferta_explicacion, formatearImporte(mensaje.importe()))
                oferta.origen == OrigenOferta.ANUNCIO -> stringResource(Res.string.aceptar_oferta_explicacion)
                else -> oferta.titulo
            },
            textoConfirmar = stringResource(Res.string.boton_aceptar),
            alConfirmar = {
                confirmar = null
                alAceptar(oferta)
            },
            alCancelar = { confirmar = null },
        )
        EstadoOferta.RECHAZADA -> DialogoConfirmacion(
            titulo = stringResource(Res.string.rechazar_oferta_pregunta),
            texto = oferta.titulo,
            textoConfirmar = stringResource(Res.string.boton_rechazar),
            alConfirmar = {
                confirmar = null
                alRechazar(oferta)
            },
            alCancelar = { confirmar = null },
        )
        else -> Unit
    }
}

// Respuesta a una oferta ("Oferta de 32,00 € aceptada") o reserva cancelada (con su motivo), centrada como las fechas
@Composable
private fun AvisoOferta(mensaje: MensajeChat) {
    val importe = stringResource(Res.string.precio, formatearImporte(mensaje.importe()))
    val aceptada = mensaje.tipo == TipoMensaje.OFERTA_ACEPTADA
    val texto = when (mensaje.tipo) {
        TipoMensaje.OFERTA_ACEPTADA -> Res.string.chat_oferta_aceptada
        TipoMensaje.OFERTA_CANCELADA -> Res.string.chat_reserva_cancelada
        else -> Res.string.chat_oferta_rechazada
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(texto, importe),
            style = MaterialTheme.typography.labelLarge,
            color = if (aceptada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        mensaje.oferta?.let {
            Text(
                it.titulo + " · " + formatearHora(mensaje.fecha),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            // Al cancelar, el motivo de quien canceló
            if (mensaje.tipo == TipoMensaje.OFERTA_CANCELADA) {
                it.motivoCancelacion?.let { motivo ->
                    Text("«$motivo»", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
            }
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

