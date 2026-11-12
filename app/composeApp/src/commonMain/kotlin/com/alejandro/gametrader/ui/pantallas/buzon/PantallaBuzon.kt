package com.alejandro.gametrader.ui.pantallas.buzon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.EstadoOferta
import com.alejandro.gametrader.modelo.Oferta
import com.alejandro.gametrader.modelo.OrigenOferta
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.aceptar_oferta_explicacion
import com.alejandro.gametrader.recursos.aceptar_oferta_pregunta
import com.alejandro.gametrader.recursos.boton_aceptar
import com.alejandro.gametrader.recursos.boton_rechazar
import com.alejandro.gametrader.recursos.buzon_enviadas
import com.alejandro.gametrader.recursos.buzon_mensajes
import com.alejandro.gametrader.ui.pantallas.chat.ListaConversaciones
import com.alejandro.gametrader.recursos.buzon_recibidas
import com.alejandro.gametrader.recursos.buzon_vacio_enviadas
import com.alejandro.gametrader.recursos.buzon_vacio_recibidas
import com.alejandro.gametrader.recursos.buzon_vacio_titulo
import com.alejandro.gametrader.recursos.contacto_titulo
import com.alejandro.gametrader.recursos.copiar_email
import com.alejandro.gametrader.recursos.email_copiado
import com.alejandro.gametrader.recursos.escribir_email
import com.alejandro.gametrader.recursos.nav_buzon
import com.alejandro.gametrader.recursos.oferta_aceptada
import com.alejandro.gametrader.recursos.oferta_de
import com.alejandro.gametrader.recursos.oferta_para
import com.alejandro.gametrader.recursos.oferta_pendiente
import com.alejandro.gametrader.recursos.oferta_rechazada
import com.alejandro.gametrader.recursos.origen_anuncio
import com.alejandro.gametrader.recursos.origen_biblioteca
import com.alejandro.gametrader.recursos.precio
import com.alejandro.gametrader.recursos.rechazar_oferta_pregunta
import com.alejandro.gametrader.ui.componentes.ELEVACION_TARJETA
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.DialogoConfirmacion
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.formatearFecha
import com.alejandro.gametrader.ui.componentes.formatearImporte
import com.alejandro.gametrader.ui.componentes.texto
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import com.alejandro.gametrader.ui.plataforma.reproducirSonido
import com.alejandro.gametrader.ui.plataforma.textoParaPortapapeles
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

// Sección Buzón: los mensajes del chat y las ofertas, en las pestañas "Mensajes", "Recibidas" y "Enviadas"
@OptIn(ExperimentalResourceApi::class)
@Composable
fun PantallaBuzon(alAbrirAnuncio: (Long) -> Unit, alAbrirChat: (usuarioId: Long, nombre: String) -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { BuzonViewModel(contenedor.ofertas) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val avisos = remember { SnackbarHostState() }

    // Cada vez que se abre el Buzón se recargan las ofertas
    LaunchedEffect(Unit) { viewModel.cargar() }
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
                    text = { Text(stringResource(Res.string.buzon_mensajes)) },
                )
                Tab(
                    selected = estado.pestana == PestanaBuzon.RECIBIDAS,
                    onClick = { viewModel.elegirPestana(PestanaBuzon.RECIBIDAS) },
                    text = { Text(stringResource(Res.string.buzon_recibidas)) },
                )
                Tab(
                    selected = estado.pestana == PestanaBuzon.ENVIADAS,
                    onClick = { viewModel.elegirPestana(PestanaBuzon.ENVIADAS) },
                    text = { Text(stringResource(Res.string.buzon_enviadas)) },
                )
            }
            estado.errorAccion?.let { Box(Modifier.padding(16.dp)) { Aviso(it.texto(), esError = true) } }

            if (estado.pestana == PestanaBuzon.MENSAJES) {
                ListaConversaciones(alAbrirChat)
                return@Column
            }
            val recibidas = estado.pestana == PestanaBuzon.RECIBIDAS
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
                                alAbrir = oferta.anuncioId?.let { id -> { alAbrirAnuncio(id) } },
                                avisos = avisos,
                            )
                        }
                    }
                }
            }
        }
        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter).padding(bottom = espacioInferiorMenu()))
    }
}

// Una oferta: sobre qué es, el importe, su estado y la otra persona. Si es una recibida pendiente,
// se puede aceptar o rechazar (con confirmación); si está aceptada, se ve el email del otro
@Composable
private fun TarjetaOferta(
    oferta: Oferta,
    recibida: Boolean,
    respondiendo: Boolean,
    alAceptar: () -> Unit,
    alRechazar: () -> Unit,
    alAbrir: (() -> Unit)?,
    avisos: SnackbarHostState,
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
            Text(
                stringResource(if (recibida) Res.string.oferta_de else Res.string.oferta_para, otro.nombre) +
                    " · " + formatearFecha(oferta.fecha),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (recibida && oferta.estado == EstadoOferta.PENDIENTE) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedButton(onClick = { confirmar = EstadoOferta.RECHAZADA }, enabled = !respondiendo, modifier = Modifier.weight(1f)) {
                        Text(stringResource(Res.string.boton_rechazar))
                    }
                    Button(onClick = { confirmar = EstadoOferta.ACEPTADA }, enabled = !respondiendo, modifier = Modifier.weight(1f)) {
                        Text(stringResource(Res.string.boton_aceptar))
                    }
                }
            }
            val email = otro.email
            if (oferta.estado == EstadoOferta.ACEPTADA && email != null) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Contacto(otro.nombre, email, avisos)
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
            texto = stringResource(Res.string.aceptar_oferta_explicacion),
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
        else -> Unit
    }
}

// Email del otro usuario en una oferta aceptada, con botones para copiarlo o escribirle. Los botones
// bajan de línea si no caben, por ejemplo con la letra del sistema muy grande
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Contacto(nombre: String, email: String, avisos: SnackbarHostState) {
    val portapapeles = LocalClipboard.current
    val enlaces = LocalUriHandler.current
    val ambito = rememberCoroutineScope()
    Text(stringResource(Res.string.contacto_titulo, nombre), style = MaterialTheme.typography.titleSmall)
    Text(email, style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = {
            ambito.launch {
                portapapeles.setClipEntry(textoParaPortapapeles(email))
                avisos.showSnackbar(getString(Res.string.email_copiado))
            }
        }) {
            Icon(Icons.Outlined.ContentCopy, contentDescription = null)
            Text(stringResource(Res.string.copiar_email), modifier = Modifier.padding(start = 6.dp))
        }
        // Si el móvil no tiene ninguna app de correo, no pasa nada: el email se puede copiar
        TextButton(onClick = { runCatching { enlaces.openUri("mailto:$email") } }) {
            Icon(Icons.Outlined.Email, contentDescription = null)
            Text(stringResource(Res.string.escribir_email), modifier = Modifier.padding(start = 6.dp))
        }
    }
}

private fun EstadoOferta.texto(): StringResource = when (this) {
    EstadoOferta.PENDIENTE -> Res.string.oferta_pendiente
    EstadoOferta.ACEPTADA -> Res.string.oferta_aceptada
    EstadoOferta.RECHAZADA -> Res.string.oferta_rechazada
}
