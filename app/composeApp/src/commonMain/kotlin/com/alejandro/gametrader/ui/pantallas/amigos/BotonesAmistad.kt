package com.alejandro.gametrader.ui.pantallas.amigos

import com.alejandro.gametrader.ui.componentes.BotonRelieve
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.RelacionAmistad
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.amigos_aceptar_solicitud
import com.alejandro.gametrader.recursos.amigos_anadir
import com.alejandro.gametrader.recursos.amigos_cancelar_pregunta
import com.alejandro.gametrader.recursos.amigos_cancelar_solicitud
import com.alejandro.gametrader.recursos.amigos_eliminar
import com.alejandro.gametrader.recursos.amigos_eliminar_pregunta
import com.alejandro.gametrader.recursos.amigos_eliminar_texto
import com.alejandro.gametrader.recursos.amigos_son_amigos
import com.alejandro.gametrader.recursos.amigos_solicitud_enviada
import com.alejandro.gametrader.recursos.chat_enviar_mensaje
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.DialogoConfirmacion
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Botones del perfil público de otro usuario: el de amistad (que cambia según la relación) y "Enviar mensaje".
// Van en una fila que baja de línea si no caben, por ejemplo con la letra del sistema muy grande
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotonesAmistad(usuarioId: Long, nombre: String, alAbrirChat: (usuarioId: Long, nombre: String) -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "relacion-$usuarioId") { RelacionViewModel(usuarioId, contenedor.amigos) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var confirmando by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (estado.relacion?.relacion) {
                null -> Unit
                RelacionAmistad.NINGUNA ->
                    BotonRelleno(Icons.Outlined.PersonAdd, Res.string.amigos_anadir, !estado.cambiando, viewModel::enviarSolicitud)
                RelacionAmistad.SOLICITUD_RECIBIDA ->
                    BotonRelleno(Icons.Outlined.Check, Res.string.amigos_aceptar_solicitud, !estado.cambiando, viewModel::aceptar)
                RelacionAmistad.SOLICITUD_ENVIADA ->
                    BotonSuave(Icons.Outlined.Schedule, Res.string.amigos_solicitud_enviada, !estado.cambiando) { confirmando = true }
                RelacionAmistad.AMIGOS ->
                    BotonSuave(Icons.Outlined.HowToReg, Res.string.amigos_son_amigos, !estado.cambiando) { confirmando = true }
            }
            BotonRelieve(onClick = { alAbrirChat(usuarioId, nombre) }) {
                Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(Res.string.chat_enviar_mensaje), modifier = Modifier.padding(start = 8.dp))
            }
        }
        estado.error?.let { Aviso(it.texto(), esError = true) }
    }

    // Cancelar una solicitud o dejar de ser amigos se confirma antes
    if (confirmando) {
        val somosAmigos = estado.relacion?.relacion == RelacionAmistad.AMIGOS
        DialogoConfirmacion(
            titulo = stringResource(if (somosAmigos) Res.string.amigos_eliminar_pregunta else Res.string.amigos_cancelar_pregunta),
            texto = stringResource(Res.string.amigos_eliminar_texto, nombre),
            textoConfirmar = stringResource(if (somosAmigos) Res.string.amigos_eliminar else Res.string.amigos_cancelar_solicitud),
            alConfirmar = {
                viewModel.eliminar()
                confirmando = false
            },
            alCancelar = { confirmando = false },
        )
    }
}

@Composable
private fun BotonRelleno(icono: ImageVector, texto: StringResource, habilitado: Boolean, alPulsar: () -> Unit) {
    Button(onClick = alPulsar, enabled = habilitado) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(texto), modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun BotonSuave(icono: ImageVector, texto: StringResource, habilitado: Boolean, alPulsar: () -> Unit) {
    FilledTonalButton(onClick = alPulsar, enabled = habilitado) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(texto), modifier = Modifier.padding(start = 8.dp))
    }
}
