package com.alejandro.gametrader.modelo

// Los valores son exactamente los mismos que en la base de datos y en la API

enum class EstadoConservacion { SIN_ABRIR, COMO_NUEVO, MUY_BUENO, BUENO, ACEPTABLE, PARA_PIEZAS }

enum class TipoProducto { CONSOLA, JUEGO, ACCESORIO }

enum class EstadoAnuncio { DISPONIBLE, RESERVADO, VENDIDO, RETIRADO }

enum class EstadoOferta { PENDIENTE, ACEPTADA, RECHAZADA }
