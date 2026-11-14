package com.alejandro.gametrader.ui.pantallas.amigos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.Vendedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.amigos_eliminar
import com.alejandro.gametrader.recursos.amigos_eliminar_pregunta
import com.alejandro.gametrader.recursos.amigos_eliminar_texto
import com.alejandro.gametrader.recursos.amigos_mis_amigos
import com.alejandro.gametrader.recursos.amigos_solicitudes
import com.alejandro.gametrader.recursos.amigos_titulo
import com.alejandro.gametrader.recursos.amigos_vacio
import com.alejandro.gametrader.recursos.amigos_vacio_texto
import com.alejandro.gametrader.recursos.boton_aceptar
import com.alejandro.gametrader.recursos.boton_rechazar
import com.alejandro.gametrader.recursos.chat_enviar_mensaje
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.DialogoConfirmacion
import com.alejandro.gametrader.ui.componentes.ELEVACION_TARJETA
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.texto
import com.alejandro.gametrader.ui.componentes.Avatar
import org.jetbrains.compose.resources.stringResource

// Ancho mínimo de cada tarjeta de amigo: una columna en el móvil y varias en horizontal o en tablet
private val ANCHO_MINIMO_AMIGO = 320.dp

// Mis amigos y las solicitudes que me han enviado. Desde aquí se abre su perfil o un chat con ellos
@Composable
fun PantallaAmigos(
    alVolver: () -> Unit,
    alAbrirPerfil: (Long) -> Unit,
    alAbrirChat: (usuarioId: Long, nombre: String) -> Unit,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { AmigosViewModel(contenedor.amigos) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var amigoAEliminar by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(topBar = { BarraSecundaria(stringResource(Res.string.amigos_titulo), alVolver) }) { margenes ->
        Column(Modifier.fillMaxSize().padding(margenes)) {
            estado.errorAccion?.let { Column(Modifier.padding(16.dp)) { Aviso(it.texto(), esError = true) } }
            when (val carga = estado.datos) {
                EstadoCarga.Cargando -> EstadoCargando()
                is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::cargar)
                is EstadoCarga.Contenido -> if (carga.datos.amigos.isEmpty() && carga.datos.solicitudes.isEmpty()) {
                    EstadoVacio(
                        icono = Icons.Outlined.Group,
                        titulo = stringResource(Res.string.amigos_vacio),
                        texto = stringResource(Res.string.amigos_vacio_texto),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(ANCHO_MINIMO_AMIGO),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (carga.datos.solicitudes.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) { Titulo(stringResource(Res.string.amigos_solicitudes)) }
                            items(carga.datos.solicitudes, key = { "s${it.id}" }) { solicitud ->
                                TarjetaUsuario(solicitud.usuario, alPulsar = { alAbrirPerfil(solicitud.usuario.id) }, accionesDebajo = {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { viewModel.rechazar(solicitud) },
                                            enabled = estado.respondiendo == null,
                                            modifier = Modifier.weight(1f),
                                        ) { Text(stringResource(Res.string.boton_rechazar)) }
                                        Button(
                                            onClick = { viewModel.aceptar(solicitud) },
                                            enabled = estado.respondiendo == null,
                                            modifier = Modifier.weight(1f),
                                        ) { Text(stringResource(Res.string.boton_aceptar)) }
                                    }
                                })
                            }
                        }
                        if (carga.datos.amigos.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) { Titulo(stringResource(Res.string.amigos_mis_amigos)) }
                            items(carga.datos.amigos, key = { "a${it.id}" }) { amigo ->
                                TarjetaUsuario(
                                    amigo,
                                    alPulsar = { alAbrirPerfil(amigo.id) },
                                    accionesDerecha = {
                                        IconButton(onClick = { alAbrirChat(amigo.id, amigo.nombre) }) {
                                            Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = stringResource(Res.string.chat_enviar_mensaje))
                                        }
                                        IconButton(onClick = { amigoAEliminar = amigo.id }, enabled = estado.respondiendo == null) {
                                            Icon(Icons.Outlined.PersonRemove, contentDescription = stringResource(Res.string.amigos_eliminar))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dejar de ser amigos siempre se confirma antes
    val amigos = (estado.datos as? EstadoCarga.Contenido)?.datos?.amigos.orEmpty()
    amigos.firstOrNull { it.id == amigoAEliminar }?.let { amigo ->
        DialogoConfirmacion(
            titulo = stringResource(Res.string.amigos_eliminar_pregunta),
            texto = stringResource(Res.string.amigos_eliminar_texto, amigo.nombre),
            textoConfirmar = stringResource(Res.string.amigos_eliminar),
            alConfirmar = {
                viewModel.eliminar(amigo)
                amigoAEliminar = null
            },
            alCancelar = { amigoAEliminar = null },
        )
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
}

// Tarjeta de un usuario: su inicial, nombre y ciudad, con botones a la derecha o debajo
@Composable
private fun TarjetaUsuario(
    usuario: Vendedor,
    alPulsar: () -> Unit,
    accionesDerecha: @Composable () -> Unit = {},
    accionesDebajo: (@Composable () -> Unit)? = null,
) {
    Card(
        onClick = alPulsar,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(ELEVACION_TARJETA),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Avatar(usuario.nombre, usuario.fotoUrl)
                Column(Modifier.weight(1f)) {
                    Text(usuario.nombre, style = MaterialTheme.typography.titleMedium)
                    usuario.ciudad?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                accionesDerecha()
            }
            accionesDebajo?.invoke()
        }
    }
}
