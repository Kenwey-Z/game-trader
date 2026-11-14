package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.boton_enviar_oferta
import com.alejandro.gametrader.recursos.cancelar
import com.alejandro.gametrader.recursos.campo_importe
import com.alejandro.gametrader.recursos.oferta_titulo
import org.jetbrains.compose.resources.stringResource

// Diálogo modal para hacer una oferta (o una contraoferta): un campo con el importe, que se valida antes de
// enviar. El error de la API, si lo hay, lo muestra quien lo usa en [error]
@Composable
fun DialogoOferta(
    explicacion: String,
    enviando: Boolean,
    error: Mensaje?,
    alEnviar: (Double) -> Unit,
    alCancelar: () -> Unit,
    titulo: String = stringResource(Res.string.oferta_titulo),
    textoEnviar: String = stringResource(Res.string.boton_enviar_oferta),
) {
    var importe by rememberSaveable { mutableStateOf("") }
    var errorImporte by rememberSaveable { mutableStateOf<ErrorCampo?>(null) }

    val enviar = {
        errorImporte = Validacion.importe(importe)
        if (errorImporte == null) alEnviar(Validacion.leerImporte(importe)!!)
    }

    AlertDialog(
        onDismissRequest = { if (!enviando) alCancelar() },
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(explicacion)
                CampoTexto(
                    valor = importe,
                    alCambiar = {
                        importe = it
                        errorImporte = null
                    },
                    etiqueta = stringResource(Res.string.campo_importe),
                    error = errorImporte,
                    tipoTeclado = KeyboardType.Decimal,
                    accionTeclado = ImeAction.Done,
                    sufijo = "€",
                )
                error?.let { Aviso(it.texto(), esError = true) }
            }
        },
        confirmButton = {
            TextButton(onClick = enviar, enabled = !enviando) {
                if (enviando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(textoEnviar)
            }
        },
        dismissButton = {
            TextButton(onClick = alCancelar, enabled = !enviando) { Text(stringResource(Res.string.cancelar)) }
        },
    )
}
