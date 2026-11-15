package com.alejandro.gametrader.ui.pantallas.acceso

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.EstadoPeticion
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.bloqueo_explicacion
import com.alejandro.gametrader.recursos.bloqueo_pendiente
import com.alejandro.gametrader.recursos.bloqueo_rechazada
import com.alejandro.gametrader.recursos.bloqueo_respuesta
import com.alejandro.gametrader.recursos.bloqueo_titulo
import com.alejandro.gametrader.recursos.boton_enviar
import com.alejandro.gametrader.recursos.boton_pedir_desbloqueo
import com.alejandro.gametrader.recursos.campo_mensaje_desbloqueo
import com.alejandro.gametrader.recursos.cancelar
import com.alejandro.gametrader.recursos.desbloqueo_explicacion
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.Mensaje
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.stringResource

// Recuadro del login cuando la cuenta está bloqueada: qué pasa con su petición de desbloqueo y, si no tiene
// una pendiente, el botón para pedirlo
@Composable
fun TarjetaCuentaBloqueada(bloqueo: CuentaBloqueada, alPedirDesbloqueo: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(Res.string.bloqueo_titulo),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            val texto = when (bloqueo.peticion) {
                EstadoPeticion.PENDIENTE -> Res.string.bloqueo_pendiente
                EstadoPeticion.RECHAZADA -> Res.string.bloqueo_rechazada
                else -> Res.string.bloqueo_explicacion
            }
            Text(stringResource(texto), color = MaterialTheme.colorScheme.onErrorContainer)
            bloqueo.respuesta?.let {
                Text(stringResource(Res.string.bloqueo_respuesta, it), color = MaterialTheme.colorScheme.onErrorContainer)
            }
            if (bloqueo.peticion != EstadoPeticion.PENDIENTE) {
                OutlinedButton(onClick = alPedirDesbloqueo) { Text(stringResource(Res.string.boton_pedir_desbloqueo)) }
            }
        }
    }
}

// Diálogo para escribir por qué deberían desbloquear la cuenta
@Composable
fun DialogoDesbloqueo(
    mensaje: String,
    error: ErrorCampo?,
    errorEnvio: Mensaje?,
    enviando: Boolean,
    alCambiar: (String) -> Unit,
    alEnviar: () -> Unit,
    alCancelar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(stringResource(Res.string.boton_pedir_desbloqueo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.desbloqueo_explicacion))
                CampoTexto(
                    valor = mensaje,
                    alCambiar = alCambiar,
                    etiqueta = stringResource(Res.string.campo_mensaje_desbloqueo),
                    error = error,
                    unaLinea = false,
                    lineasMinimas = 4,
                    accionTeclado = ImeAction.Default,
                    maximo = Limites.MENSAJE_DESBLOQUEO,
                )
                errorEnvio?.let { Aviso(it.texto(), esError = true) }
            }
        },
        confirmButton = { TextButton(onClick = alEnviar, enabled = !enviando) { Text(stringResource(Res.string.boton_enviar)) } },
        dismissButton = { TextButton(onClick = alCancelar) { Text(stringResource(Res.string.cancelar)) } },
    )
}
