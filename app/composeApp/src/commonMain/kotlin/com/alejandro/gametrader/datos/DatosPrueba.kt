package com.alejandro.gametrader.datos

import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.EstadoConservacion

// Anuncios de ejemplo para ver el catálogo antes de conectarlo con la API (fase 4)
val anunciosPrueba = listOf(
    Anuncio(1, "The Legend of Zelda: Ocarina of Time", "Nintendo 64", 45.0, EstadoConservacion.MUY_BUENO, false, true),
    Anuncio(2, "Super Mario World", "Super Nintendo", 60.0, EstadoConservacion.COMO_NUEVO, true, true),
    Anuncio(3, "Game Boy Color", "Game Boy Color", 70.0, EstadoConservacion.BUENO, false, false),
    Anuncio(4, "Final Fantasy VII", "PlayStation", 35.0, EstadoConservacion.ACEPTABLE, true, true),
    Anuncio(5, "Sonic the Hedgehog 2", "Mega Drive", 25.0, EstadoConservacion.MUY_BUENO, true, false),
    Anuncio(6, "Nintendo 64", "Nintendo 64", 30.0, EstadoConservacion.PARA_PIEZAS, false, false),
    Anuncio(7, "Pokémon Edición Oro", "Game Boy Color", 120.0, EstadoConservacion.SIN_ABRIR, true, true),
)
