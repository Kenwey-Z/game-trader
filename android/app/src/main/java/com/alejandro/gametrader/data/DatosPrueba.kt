package com.alejandro.gametrader.data

import com.alejandro.gametrader.model.Anuncio
import com.alejandro.gametrader.model.EstadoConservacion

val anunciosPrueba = listOf(
    Anuncio(
        id = 1,
        titulo = "The Legend of Zelda: Ocarina of Time",
        plataforma = "Nintendo 64",
        precio = 45.0,
        incluyeManual = true,
        incluyeCaja = false,
        estadoConservacion = EstadoConservacion.MUY_BUENO
    ),
    Anuncio(
        id = 2,
        titulo = "Super Mario World",
        plataforma = "Super Nintendo",
        precio = 60.0,
        incluyeManual = true,
        incluyeCaja = true,
        estadoConservacion = EstadoConservacion.COMO_NUEVO
    ),
    Anuncio(
        id = 3,
        titulo = "Consola Game Boy Color Morada",
        plataforma = "Game Boy Color",
        precio = 70.0,
        incluyeManual = false,
        incluyeCaja = false,
        estadoConservacion = EstadoConservacion.BUENO
    ),
    Anuncio(
        id = 4,
        titulo = "Final Fantasy VII",
        plataforma = "PlayStation",
        precio = 35.0,
        incluyeManual = true,
        incluyeCaja = true,
        estadoConservacion = EstadoConservacion.ACEPTABLE
    ),
    Anuncio(
        id = 5,
        titulo = "Sonic the Hedgehog 2",
        plataforma = "Mega Drive",
        precio = 25.0,
        incluyeManual = false,
        incluyeCaja = true,
        estadoConservacion = EstadoConservacion.MUY_BUENO
    ),
    Anuncio(
        id = 6,
        titulo = "Consola Nintendo 64 (no enciende)",
        plataforma = "Nintendo 64",
        precio = 30.0,
        incluyeManual = false,
        incluyeCaja = false,
        estadoConservacion = EstadoConservacion.PARA_PIEZAS
    ),
    Anuncio(
        id = 7,
        titulo = "Pokémon Edición Oro",
        plataforma = "Game Boy Color",
        precio = 120.0,
        incluyeManual = true,
        incluyeCaja = true,
        estadoConservacion = EstadoConservacion.SIN_ABRIR
    )
)