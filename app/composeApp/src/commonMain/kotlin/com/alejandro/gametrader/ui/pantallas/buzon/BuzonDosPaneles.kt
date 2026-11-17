package com.alejandro.gametrader.ui.pantallas.buzon

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.buzon_elige_chat_texto
import com.alejandro.gametrader.recursos.buzon_elige_chat_titulo
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.pantallas.chat.PantallaChat
import org.jetbrains.compose.resources.stringResource

// La lista ocupa una parte del ancho, entre estos dos límites: así el chat tiene sitio también en una ventana pequeña
private val ANCHO_MINIMO_LISTA = 300.dp
private val ANCHO_MAXIMO_LISTA = 420.dp
private const val PROPORCION_LISTA = 0.42f

// El Buzón en el ordenador con la ventana ancha: a la izquierda, el Buzón de siempre (ofertas y conversaciones), y a
// la derecha, el chat que se abre, sin salir del Buzón. Al principio, a la derecha se invita a elegir una conversación
@Composable
fun BuzonDosPaneles(alAbrirAnuncio: (Long) -> Unit, alAbrirPerfil: (Long) -> Unit) {
    var chatId by rememberSaveable { mutableStateOf<Long?>(null) }
    var chatNombre by rememberSaveable { mutableStateOf("") }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val anchoLista = (maxWidth * PROPORCION_LISTA).coerceIn(ANCHO_MINIMO_LISTA, ANCHO_MAXIMO_LISTA)
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(anchoLista).fillMaxHeight()) {
                PantallaBuzon(
                    alAbrirAnuncio = alAbrirAnuncio,
                    alAbrirChat = { id, nombre ->
                        chatId = id
                        chatNombre = nombre
                    },
                )
            }
            VerticalDivider()
            Box(Modifier.weight(1f).fillMaxHeight()) {
                val id = chatId
                if (id == null) {
                    EstadoVacio(
                        icono = Icons.Outlined.ChatBubbleOutline,
                        titulo = stringResource(Res.string.buzon_elige_chat_titulo),
                        texto = stringResource(Res.string.buzon_elige_chat_texto),
                    )
                } else {
                    // Cada conversación con su propio estado: al cambiar de una a otra no se mezclan
                    key(id) {
                        PantallaChat(usuarioId = id, nombre = chatNombre, alVolver = { chatId = null }, alAbrirPerfil = alAbrirPerfil)
                    }
                }
            }
        }
    }
}
