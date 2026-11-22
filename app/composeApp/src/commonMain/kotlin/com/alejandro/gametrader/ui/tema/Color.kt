package com.alejandro.gametrader.ui.tema

import androidx.compose.ui.graphics.Color

// Paleta neumórfica: todo (fondo, tarjetas, botones) es del mismo tono, y las cosas se distinguen por su relieve, con
// una luz arriba a la izquierda y una sombra abajo a la derecha. El texto sigue siendo casi negro (o blanco) para que
// se lea bien: el contraste de los textos con el fondo pasa de 4,5:1, el mínimo de accesibilidad (TemaTest)

// Modo claro: un gris azulado muy claro
val FondoClaro = Color(0xFFE4E8EE)
val TarjetaClara = Color(0xFFFFFFFF)
val GrisSuaveClaro = Color(0xFFD9DEE6)
val GrisMarcadoClaro = Color(0xFFCDD3DC)
val Negro = Color(0xFF16161A)
val GrisTextoClaro = Color(0xFF55565E)
val LuzClara = Color(0xFFFFFFFF)
val SombraClara = Color(0xFFA3B1C6)

// Modo oscuro: gris pizarra
val FondoOscuro = Color(0xFF23262B)
val GrisSuaveOscuro = Color(0xFF2C3036)
val GrisMarcadoOscuro = Color(0xFF363B42)
val BlancoTexto = Color(0xFFFFFFFF)
val GrisTextoOscuro = Color(0xFFA9ABB3)
val LuzOscura = Color(0xFF353A41)
val SombraOscura = Color(0xFF0E1012)

// Errores: un rojo apagado, el único color fuera de la escala de grises, para que se distingan
val RojoErrorClaro = Color(0xFFB3261E)
val RojoErrorOscuro = Color(0xFFF2B8B5)
