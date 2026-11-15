package com.alejandro.gametrader.ui.pantallas.buzon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.modelo.EstadoOferta
import com.alejandro.gametrader.modelo.Oferta
import com.alejandro.gametrader.modelo.OrigenOferta
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.aceptar_contraoferta_explicacion
import com.alejandro.gametrader.recursos.aceptar_oferta_explicacion
import com.alejandro.gametrader.recursos.aceptar_oferta_pregunta
import com.alejandro.gametrader.recursos.boton_aceptar
import com.alejandro.gametrader.recursos.boton_cancelar_reserva
import com.alejandro.gametrader.recursos.boton_contraofertar
import com.alejandro.gametrader.recursos.boton_enviar_contraoferta
import com.alejandro.gametrader.recursos.boton_rechazar
import com.alejandro.gametrader.recursos.buzon_enviadas
import com.alejandro.gametrader.recursos.buzon_ir_al_chat
import com.alejandro.gametrader.recursos.buzon_mensajes
import com.alejandro.gametrader.recursos.buzon_recibidas
import com.alejandro.gametrader.recursos.buzon_vacio_enviadas
import com.alejandro.gametrader.recursos.buzon_vacio_recibidas
import com.alejandro.gametrader.recursos.buzon_vacio_titulo
import com.alejandro.gametrader.recursos.contraoferta_explicacion
import com.alejandro.gametrader.recursos.contraoferta_importe
import com.alejandro.gametrader.recursos.contraoferta_titulo
import com.alejandro.gametrader.recursos.nav_buzon
import com.alejandro.gametrader.recursos.oferta_de
import com.alejandro.gametrader.recursos.oferta_para
import com.alejandro.gametrader.recursos.origen_anuncio
import com.alejandro.gametrader.recursos.origen_biblioteca
import com.alejandro.gametrader.recursos.precio
import com.alejandro.gametrader.recursos.rechazar_oferta_pregunta
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.DialogoCancelarReserva
import com.alejandro.gametrader.ui.componentes.DialogoConfirmacion
import com.alejandro.gametrader.ui.componentes.DialogoOferta
import com.alejandro.gametrader.ui.componentes.ELEVACION_TARJETA
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.TextoConContador
import com.alejandro.gametrader.ui.componentes.ZonaRecargable
import com.alejandro.gametrader.ui.componentes.formatearFecha
import com.alejandro.gametrader.ui.componentes.formatearImporte
import com.alejandro.gametrader.ui.componentes.texto
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import com.alejandro.gametrader.ui.pantallas.chat.ListaConversaciones
import com.alejandro.gametrader.ui.plataforma.reproducirSonido
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.stringResource

// Sección Buzón: los mensajes del chat y las ofertas, en las pestañas "Mensajes", "Recibidas" y "Enviadas"
@OptIn(ExperimentalResourceApi::class)
@Composable
fun PantallaBuzon(alAbrirAnuncio: (Long) -> Unit, alAbrirChat: (usuarioId: Long, nombre: String) -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { BuzonViewModel(contenedor.ofertas, contenedor.notificaciones) }
    val avisos by contenedor.notificaciones.actuales.collectAsStateWithLifecycle()
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    // Cada vez que se abre el Buzón se recargan las ofertas
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }
    // Y en cuanto llega una oferta o una contraoferta nueva, sin tener que salir y volver
    LaunchedEffect(avisos.ofertasPorResponder, avisos.contraofertas) { viewModel.cargar() }
    // Al aceptar una oferta suena el sonido de la app
    LaunchedEffect(Unit) {
        viewModel.ofertaAceptada.collect { reproducirSonido(Res.readBytes("files/oferta_aceptada.wav")) }
    }

    val margenSuperior = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(top = margenSuperior + 16.dp)) {
            Text(
                stringResource(Res.string.nav_buzon),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            PrimaryTabRow(selectedTabIndex = estado.pestana.ordinal, containerColor = MaterialTheme.colorScheme.background) {
                Tab(
                    selected = estado.pestana == PestanaBuzon.MENSAJES,
                    onClick = { viewModel.elegirPestana(PestanaBuzon.MENSAJES) },
                    text = { TextoConContador(stringResource(Res.string.buzon_mensajes), avisos.mensajesNoLeidos) },
                )
                Tab(
                    selected = estado.pestana == PestanaBuzon.RECIBIDAS,
                    onClick = { viewModel.elegirPestana(PestanaBuzon.RECIBIDAS) },
                    text = { TextoConContador(stringResource(Res.string.buzon_recibidas), avisos.ofertasPorResponder) },
                )
                Tab(
                    selected = estado.pestana == PestanaBuzon.ENVIADAS,
                    onClick = { viewModel.elegirPestana(PestanaBuzon.ENVIADAS) },
                    text = { TextoConContador(stringResource(Res.string.buzon_enviadas), avisos.contraofertas) },
                )
            }
            estado.errorAccion?.let { Box(Modifier.padding(16.dp)) { Aviso(it.texto(), esError = true) } }

            if (estado.pestana == PestanaBuzon.MENSAJES) {
                ListaConversaciones(alAbrirChat)
                return@Column
            }
            val recibidas = estado.pestana == PestanaBuzon.RECIBIDAS
            ZonaRecargable(alRecargar = viewModel::recargar) {
            when (val carga = if (recibidas) estado.recibidas else estado.enviadas) {
                EstadoCarga.Cargando -> EstadoCargando()
                is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::reintentar)
                is EstadoCarga.Contenido -> if (carga.datos.isEmpty()) {
                    EstadoVacio(
                        icono = Icons.Outlined.Inbox,
                        titulo = stringResource(Res.string.buzon_vacio_titulo),
                        texto = stringResource(if (recibidas) Res.string.buzon_vacio_recibidas else Res.string.buzon_vacio_enviadas),
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = espacioInferiorMenu()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(carga.datos, key = { it.id }) { oferta ->
                            TarjetaOferta(
                                oferta = oferta,
                                recibida = recibidas,
                                respondiendo = estado.respondiendo == oferta.id,
                                alAceptar = { viewModel.aceptar(oferta) },
                                alRechazar = { viewModel.rechazar(oferta) },
                                alContraofertar = { viewModel.abrirContraoferta(oferta) },
                                alCancelarReserva = { motivo -> viewModel.cancelar(oferta, motivo) },
                                alAbrir = oferta.anuncioId?.let { id -> { alAbrirAnuncio(id) } },
                                alAbrirChat = { (if (recibidas) oferta.comprador else oferta.vendedor).let { alAbrirChat(it.id, it.nombre) } },
                            )
                        }
                    }
                }
            }
            }
        }
    }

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
}

// Una oferta: sobre qué es, el importe, la contraoferta si la hay, su estado y la otra persona. Si me toca
// responder (una recibida pendiente, o una enviada con contraoferta), se puede aceptar o rechazar con
// confirmación; a una recibida pendiente también se le puede contraofertar. Para hablar, "Ir al chat"
@Composable
private fun TarjetaOferta(
    oferta: Oferta,
    recibida: Boolean,
    respondiendo: Boolean,
    alAceptar: () -> Unit,
    alRechazar: () -> Unit,
    alContraofertar: () -> Unit,
    alCancelarReserva: (motivo: String) -> Unit,
    alAbrir: (() -> Unit)?,
    alAbrirChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmar by rememberSaveable { mutableStateOf<EstadoOferta?>(null) }
    val otro = if (recibida) oferta.comprador else oferta.vendedor
    val contenido: @Composable () -> Unit = {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(if (oferta.origen == OrigenOferta.ANUNCIO) Res.string.origen_anuncio else Res.string.origen_biblioteca).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(oferta.estado.texto()),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (oferta.estado == EstadoOferta.ACEPTADA) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(oferta.titulo, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(Res.string.precio, formatearImporte(oferta.importe)), style = MaterialTheme.typography.headlineSmall)
            oferta.contraoferta?.let {
                Text(stringResource(Res.string.contraoferta_importe, formatearImporte(it)), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                stringResource(if (recibida) Res.string.oferta_de else Res.string.oferta_para, otro.nombre) +
                    " · " + formatearFecha(oferta.fecha),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // En recibidas soy el vendedor, y en enviadas el comprador
            val meToca = if (recibida) oferta.estado == EstadoOferta.PENDIENTE else oferta.estado == EstadoOferta.CONTRAOFERTA
            if (meToca) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedButton(onClick = { confirmar = EstadoOferta.RECHAZADA }, enabled = !respondiendo, modifier = Modifier.weight(1f)) {
                        Text(stringResource(Res.string.boton_rechazar))
                    }
                    Button(onClick = { confirmar = EstadoOferta.ACEPTADA }, enabled = !respondiendo, modifier = Modifier.weight(1f)) {
                        Text(stringResource(Res.string.boton_aceptar))
                    }
                }
                if (recibida) {
                    OutlinedButton(onClick = alContraofertar, enabled = !respondiendo, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(Res.string.boton_contraofertar))
                    }
                }
            }
            // Una reserva la pueden cancelar los dos, mientras el anuncio no se haya vendido
            if (oferta.estado == EstadoOferta.ACEPTADA && oferta.estadoAnuncio != EstadoAnuncio.VENDIDO) {
                OutlinedButton(onClick = { confirmar = EstadoOferta.CANCELADA }, enabled = !respondiendo, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(Res.string.boton_cancelar_reserva))
                }
            }
            TextButton(onClick = alAbrirChat, modifier = Modifier.align(Alignment.End)) {
                Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null)
                Text(stringResource(Res.string.buzon_ir_al_chat), modifier = Modifier.padding(start = 6.dp))
            }
        }
    }

    val colores = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    if (alAbrir != null) {
        Card(onClick = alAbrir, modifier = modifier.fillMaxWidth(), colors = colores, shape = MaterialTheme.shapes.large, elevation = CardDefaults.cardElevation(ELEVACION_TARJETA)) { contenido() }
    } else {
        Card(modifier = modifier.fillMaxWidth(), colors = colores, shape = MaterialTheme.shapes.large, elevation = CardDefaults.cardElevation(ELEVACION_TARJETA)) { contenido() }
    }

    when (confirmar) {
        EstadoOferta.ACEPTADA -> DialogoConfirmacion(
            titulo = stringResource(Res.string.aceptar_oferta_pregunta),
            // El comprador acepta el precio de la contraoferta; el vendedor, lo que pasará con el anuncio
            texto = oferta.contraoferta?.takeIf { !recibida }?.let { stringResource(Res.string.aceptar_contraoferta_explicacion, formatearImporte(it)) }
                ?: stringResource(Res.string.aceptar_oferta_explicacion),
            textoConfirmar = stringResource(Res.string.boton_aceptar),
            alConfirmar = {
                confirmar = null
                alAceptar()
            },
            alCancelar = { confirmar = null },
        )
        EstadoOferta.RECHAZADA -> DialogoConfirmacion(
            titulo = stringResource(Res.string.rechazar_oferta_pregunta),
            texto = oferta.titulo,
            textoConfirmar = stringResource(Res.string.boton_rechazar),
            alConfirmar = {
                confirmar = null
                alRechazar()
            },
            alCancelar = { confirmar = null },
        )
        EstadoOferta.CANCELADA -> DialogoCancelarReserva(
            alConfirmar = { motivo ->
                confirmar = null
                alCancelarReserva(motivo)
            },
            alCancelar = { confirmar = null },
        )
        else -> Unit
    }
}
