package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.boton_cancelar_reserva
import com.alejandro.gametrader.recursos.campo_motivo
import com.alejandro.gametrader.recursos.cancelar_reserva_explicacion
import com.alejandro.gametrader.recursos.cancelar_reserva_pregunta
import com.alejandro.gametrader.recursos.volver
import org.jetbrains.compose.resources.stringResource

// Confirmación para cancelar una reserva, con un motivo opcional que verá la otra persona
@Composable
fun DialogoCancelarReserva(alConfirmar: (motivo: String) -> Unit, alCancelar: () -> Unit) {
    var motivo by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(stringResource(Res.string.cancelar_reserva_pregunta)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.cancelar_reserva_explicacion))
                CampoTexto(
                    valor = motivo,
                    alCambiar = { motivo = it },
                    etiqueta = stringResource(Res.string.campo_motivo),
                    error = null,
                    unaLinea = false,
                    lineasMinimas = 2,
                    accionTeclado = ImeAction.Default,
                    maximo = Limites.MOTIVO_CANCELACION,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { alConfirmar(motivo) }) {
                Text(stringResource(Res.string.boton_cancelar_reserva), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text(stringResource(Res.string.volver)) } },
    )
}
