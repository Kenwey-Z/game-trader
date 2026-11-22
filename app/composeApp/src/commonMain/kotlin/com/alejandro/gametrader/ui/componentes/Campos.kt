package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.remember
import com.alejandro.gametrader.ui.tema.DISTANCIA_RELIEVE
import com.alejandro.gametrader.ui.tema.animarHundimiento
import com.alejandro.gametrader.ui.tema.relieve
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.recortar
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.mostrar_contrasena
import com.alejandro.gametrader.recursos.ocultar_contrasena
import org.jetbrains.compose.resources.stringResource

// Campo de texto de los formularios: muestra debajo el error del campo, si lo hay. Con [maximo], no deja escribir
// más caracteres (tampoco al pegar) y enseña el contador "120/500", que cambia de color al llegar al límite
@Composable
fun CampoTexto(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    error: ErrorCampo?,
    modifier: Modifier = Modifier,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    accionTeclado: ImeAction = ImeAction.Next,
    unaLinea: Boolean = true,
    lineasMinimas: Int = 1,
    habilitado: Boolean = true,
    sufijo: String? = null,
    maximo: Int? = null,
    // Texto de ayuda debajo, cuando no hay error (por ejemplo, "Disponible")
    ayuda: String? = null,
    prefijo: String? = null,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = { nuevo -> alCambiar(if (maximo != null) nuevo.recortar(maximo) else nuevo) },
        label = { Text(etiqueta) },
        isError = error != null,
        supportingText = if (error == null && maximo == null && ayuda == null) null else {
            {
                Row {
                    Text(error?.let { stringResource(it.texto()) } ?: ayuda.orEmpty(), modifier = Modifier.weight(1f))
                    if (maximo != null) ContadorCaracteres(valor.length, maximo)
                }
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = tipoTeclado, imeAction = accionTeclado),
        singleLine = unaLinea,
        minLines = lineasMinimas,
        enabled = habilitado,
        suffix = sufijo?.let { { Text(it) } },
        prefix = prefijo?.let { { Text(it) } },
        modifier = modifier.fillMaxWidth(),
    )
}

// Campo de contraseña con un botón para mostrarla u ocultarla
@Composable
fun CampoContrasena(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    error: ErrorCampo?,
    modifier: Modifier = Modifier,
    accionTeclado: ImeAction = ImeAction.Done,
    alConfirmar: (() -> Unit)? = null,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it.texto())) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = accionTeclado),
        keyboardActions = KeyboardActions(onDone = { alConfirmar?.invoke() }),
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = stringResource(
                        if (visible) Res.string.ocultar_contrasena else Res.string.mostrar_contrasena,
                    ),
                )
            }
        },
        modifier = modifier.fillMaxWidth(),
    )
}

// Botón principal de un formulario: del color principal (para que destaque y se lea bien) y en relieve, se hunde al
// pulsarlo. Mientras se envía, muestra una rueda de carga y no se puede pulsar
@Composable
fun BotonPrincipal(
    texto: String,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    cargando: Boolean = false,
    habilitado: Boolean = true,
) {
    val interaccion = remember { MutableInteractionSource() }
    val hundimiento by animarHundimiento(interaccion)
    val activo = habilitado && !cargando
    Button(
        onClick = alPulsar,
        enabled = activo,
        interactionSource = interaccion,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .relieve(CircleShape, distancia = if (activo) DISTANCIA_RELIEVE else 0.dp) { hundimiento },
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (cargando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Text(texto, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

// Contador "120/500" de un campo con límite. Al llegar al máximo se pinta del color de error
@Composable
fun ContadorCaracteres(actual: Int, maximo: Int) {
    Text(
        "$actual/$maximo",
        style = MaterialTheme.typography.bodySmall,
        color = if (actual >= maximo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
