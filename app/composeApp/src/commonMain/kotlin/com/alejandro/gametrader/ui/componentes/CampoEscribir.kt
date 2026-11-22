package com.alejandro.gametrader.ui.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.alejandro.gametrader.ui.tema.LocalRelieve
import com.alejandro.gametrader.ui.tema.animarHundimiento
import com.alejandro.gametrader.ui.tema.relieve
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.recortar
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.emoticonos_abrir
import com.alejandro.gametrader.recursos.emoticonos_cerrar
import com.alejandro.gametrader.ui.plataforma.CON_RATON
import org.jetbrains.compose.resources.stringResource

// Barra de abajo para escribir y enviar, la del chat y la de los comentarios. Si el envío falla, el texto
// se queda y debajo sale el error. No tiene fondo propio: la caja de texto es un hueco hundido en el fondo, y el botón
// de enviar, un círculo en relieve que se rellena del color principal cuando hay algo que enviar.
// Dentro del bocadillo, un botón abre el selector de emoticonos, que los pone donde está el cursor.
// En el ordenador, Enter envía y Mayús+Enter baja de línea, como en los chats de escritorio
@Composable
fun CampoEscribir(
    texto: String,
    textoVacio: String,
    descripcionEnviar: String,
    enviando: Boolean,
    error: String?,
    alCambiar: (String) -> Unit,
    alEnviar: () -> Unit,
    // Longitud máxima del texto: no se deja escribir más, y debajo se ve el contador
    maximo: Int,
) {
    val forma = MaterialTheme.shapes.extraLarge
    var verEmoticonos by rememberSaveable { mutableStateOf(false) }
    // El texto con la posición del cursor, para poner los emoticonos donde está. Si el texto cambia desde fuera
    // (por ejemplo, se vacía al enviar), se toma el nuevo con el cursor al final
    var campo by remember { mutableStateOf(TextFieldValue(texto, TextRange(texto.length))) }
    val valor = if (campo.text == texto) campo else TextFieldValue(texto, TextRange(texto.length))
    val puedeEnviar = texto.isNotBlank() && !enviando
    val enviar = {
        verEmoticonos = false
        alEnviar()
    }

    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (verEmoticonos) {
            SelectorEmoticonos(alElegir = { emoticono ->
                insertarTexto(valor, emoticono, maximo)?.let { nuevo ->
                    campo = nuevo
                    alCambiar(nuevo.text)
                }
            })
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(
                value = valor,
                onValueChange = { nuevo ->
                    val recortado = nuevo.text.recortar(maximo)
                    campo = if (recortado == nuevo.text) nuevo else TextFieldValue(recortado, TextRange(recortado.length))
                    alCambiar(recortado)
                },
                placeholder = { Text(textoVacio) },
                maxLines = 4,
                shape = forma,
                isError = error != null,
                trailingIcon = {
                    IconButton(onClick = { verEmoticonos = !verEmoticonos }) {
                        Icon(
                            if (verEmoticonos) Icons.Outlined.Keyboard else Icons.Outlined.EmojiEmotions,
                            contentDescription = stringResource(if (verEmoticonos) Res.string.emoticonos_cerrar else Res.string.emoticonos_abrir),
                        )
                    }
                },
                // Sin borde ni relleno: el hueco hundido ya dice dónde se escribe
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    errorContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    errorIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier
                    .weight(1f)
                    .relieve(forma, distancia = 4.dp, hundimiento = { 1f })
                    .onPreviewKeyEvent { evento ->
                        val enviarConEnter = CON_RATON && esEnter(evento) && !evento.isShiftPressed
                        // Con Enter no se baja de línea aunque no se pueda enviar (texto vacío o enviándose)
                        if (enviarConEnter && evento.type == KeyEventType.KeyDown && puedeEnviar) enviar()
                        enviarConEnter
                    },
            )
            BotonEnviar(puedeEnviar, enviando, descripcionEnviar, enviar)
        }
        // El error a la izquierda y, en cuanto se empieza a escribir, el contador a la derecha
        if (error != null || texto.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 64.dp)) {
                Text(
                    error.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                ContadorCaracteres(texto.length, maximo)
            }
        }
    }
}

// Botón de enviar: un círculo en relieve. Con algo que enviar se rellena (con una transición) del color principal y el
// icono pasa al color de encima, para que se vea que ya se puede pulsar; al pulsarlo se hunde
@Composable
private fun BotonEnviar(activo: Boolean, enviando: Boolean, descripcion: String, alPulsar: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    val interaccion = remember { MutableInteractionSource() }
    val hundimiento by animarHundimiento(interaccion)
    val relleno by animateColorAsState(if (activo) colores.primary else LocalRelieve.current.fondo)
    val colorIcono by animateColorAsState(if (activo) colores.onPrimary else colores.onSurfaceVariant)
    Box(
        Modifier
            .size(52.dp)
            .relieve(CircleShape, distancia = 5.dp) { hundimiento }
            .clip(CircleShape)
            .background(relleno)
            .clickable(interactionSource = interaccion, indication = null, enabled = activo, role = Role.Button, onClick = alPulsar),
        contentAlignment = Alignment.Center,
    ) {
        if (enviando) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = colores.onSurface)
        } else {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = descripcion, tint = colorIcono)
        }
    }
}

// Enter del teclado principal o del numérico
private fun esEnter(evento: KeyEvent): Boolean = evento.key == Key.Enter || evento.key == Key.NumPadEnter

// Pone [nuevo] donde está el cursor (sustituyendo lo seleccionado) y deja el cursor detrás. Null si no cabe
fun insertarTexto(valor: TextFieldValue, nuevo: String, maximo: Int): TextFieldValue? {
    val inicio = valor.selection.min
    val texto = valor.text.replaceRange(inicio, valor.selection.max, nuevo)
    if (texto.length > maximo) return null
    return TextFieldValue(texto, TextRange(inicio + nuevo.length))
}
