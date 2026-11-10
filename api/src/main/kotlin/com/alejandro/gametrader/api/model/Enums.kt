package com.alejandro.gametrader.api.model

// Los valores coinciden exactamente con los ENUM de database/schema.sql y con los de la app Android

enum class Rol { USUARIO, ADMIN }

enum class TipoProducto { CONSOLA, JUEGO, ACCESORIO }

enum class EstadoConservacion { SIN_ABRIR, COMO_NUEVO, MUY_BUENO, BUENO, ACEPTABLE, PARA_PIEZAS }

enum class EstadoAnuncio { DISPONIBLE, RESERVADO, VENDIDO, RETIRADO }

enum class EstadoOferta { PENDIENTE, ACEPTADA, RECHAZADA }
