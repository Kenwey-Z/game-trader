package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Badge
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp

// A partir de aquí se enseña "99+", para que el punto no crezca sin fin
private const val MAXIMO_CONTADOR = 99

// Punto con el número de cosas pendientes (mensajes, ofertas...). Con 0 no se dibuja nada
@Composable
fun Contador(numero: Long) {
    if (numero <= 0) return
    Badge { Text(if (numero > MAXIMO_CONTADOR) "$MAXIMO_CONTADOR+" else numero.toString()) }
}

// Un texto con su contador al lado, para las pestañas y las opciones de los menús
@Composable
fun TextoConContador(texto: String, numero: Long) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(texto)
        Contador(numero)
    }
}
