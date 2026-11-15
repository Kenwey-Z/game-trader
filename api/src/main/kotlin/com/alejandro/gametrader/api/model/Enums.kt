package com.alejandro.gametrader.api.model

// Los valores coinciden exactamente con los ENUM de database/schema.sql y con los de la app

enum class Rol { USUARIO, ADMIN }

enum class TipoProducto { CONSOLA, JUEGO, ACCESORIO }

enum class EstadoConservacion { SIN_ABRIR, COMO_NUEVO, MUY_BUENO, BUENO, ACEPTABLE, PARA_PIEZAS }

enum class EstadoAnuncio { DISPONIBLE, RESERVADO, VENDIDO, RETIRADO }

// CONTRAOFERTA: el vendedor ha propuesto otro precio y ahora le toca responder al comprador.
// CANCELADA: se aceptó, pero una de las dos partes canceló la reserva después
enum class EstadoOferta { PENDIENTE, CONTRAOFERTA, ACEPTADA, RECHAZADA, CANCELADA }

// Sobre qué se hace una oferta: un anuncio publicado o un objeto de la biblioteca de alguien
enum class OrigenOferta { ANUNCIO, BIBLIOTECA }

enum class EstadoAmistad { PENDIENTE, ACEPTADA }

// Relación entre el usuario conectado y otro, para saber qué botón mostrar en su perfil.
// No se guarda en la base de datos: se deduce de la tabla amistad
enum class RelacionAmistad { NINGUNA, SOLICITUD_ENVIADA, SOLICITUD_RECIBIDA, AMIGOS }

// Qué es cada mensaje del chat: un texto escrito por el usuario o un aviso de una oferta (hecha, contraofertada,
// aceptada o rechazada)
enum class TipoMensaje { TEXTO, OFERTA, CONTRAOFERTA, OFERTA_ACEPTADA, OFERTA_RECHAZADA, OFERTA_CANCELADA }

// Tipos de aviso: una reserva que me han cancelado, o un anuncio nuevo de algo de mi lista de deseos
enum class TipoAviso { RESERVA_CANCELADA, DESEO_EN_VENTA }
