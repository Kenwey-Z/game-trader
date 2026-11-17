package com.alejandro.gametrader.ui.pantallas.buzon

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.ui.pantallas.chat.PantallaChat

// Cuando hay un chat abierto, la lista ocupa una parte del ancho, entre estos dos límites: así el chat tiene sitio
// también en una ventana pequeña
private val ANCHO_MINIMO_LISTA = 300.dp
private val ANCHO_MAXIMO_LISTA = 420.dp
private const val PROPORCION_LISTA = 0.42f

// El Buzón en el ordenador con la ventana ancha. Mientras no hay ninguna conversación abierta, es el Buzón de siempre
// a todo el ancho (sin un panel vacío al lado). Al abrir una, se divide en dos: el Buzón a la izquierda y el chat a la
// derecha, sin salir del Buzón. Al cerrar el chat (flecha atrás), el Buzón vuelve a ocupar todo
@Composable
fun BuzonDosPaneles(alAbrirAnuncio: (Long) -> Unit, alAbrirPerfil: (Long) -> Unit) {
    var chatId by rememberSaveable { mutableStateOf<Long?>(null) }
    var chatNombre by rememberSaveable { mutableStateOf("") }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val abierto = chatId != null
        val anchoConChat = (maxWidth * PROPORCION_LISTA).coerceIn(ANCHO_MINIMO_LISTA, ANCHO_MAXIMO_LISTA)
        // La lista se encoge con una animación al abrir un chat, y vuelve a crecer al cerrarlo
        val anchoLista by animateDpAsState(if (abierto) anchoConChat else maxWidth)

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
            AnimatedVisibility(
                visible = abierto,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally(),
            ) {
                Row(Modifier.fillMaxHeight()) {
                    VerticalDivider()
                    // Cada conversación con su propio estado: al cambiar de una a otra no se mezclan
                    chatId?.let { id ->
                        key(id) {
                            PantallaChat(usuarioId = id, nombre = chatNombre, alVolver = { chatId = null }, alAbrirPerfil = alAbrirPerfil)
                        }
                    }
                }
            }
        }
    }
}
