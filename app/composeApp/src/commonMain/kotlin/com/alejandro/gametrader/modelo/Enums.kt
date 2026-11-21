package com.alejandro.gametrader.modelo

import kotlinx.serialization.Serializable

// Los valores son exactamente los mismos que en la base de datos y en la API

@Serializable
enum class EstadoConservacion { SIN_ABRIR, COMO_NUEVO, MUY_BUENO, BUENO, ACEPTABLE, PARA_PIEZAS }

@Serializable
enum class TipoProducto { CONSOLA, JUEGO, ACCESORIO }

@Serializable
enum class EstadoAnuncio { DISPONIBLE, RESERVADO, VENDIDO, RETIRADO }

// CONTRAOFERTA: el vendedor ha propuesto otro precio y le toca responder al comprador. CANCELADA: se aceptó,
// pero una de las dos partes canceló la reserva
@Serializable
enum class EstadoOferta { PENDIENTE, CONTRAOFERTA, ACEPTADA, RECHAZADA, CANCELADA }

// Relación con otro usuario, para saber qué botón de amistad se ve en su perfil
@Serializable
enum class RelacionAmistad { NINGUNA, SOLICITUD_ENVIADA, SOLICITUD_RECIBIDA, AMIGOS }

// Qué es cada mensaje del chat: un texto o un aviso de oferta (hecha, contraofertada, aceptada o rechazada)
@Serializable
enum class TipoMensaje { TEXTO, OFERTA, CONTRAOFERTA, OFERTA_ACEPTADA, OFERTA_RECHAZADA, OFERTA_CANCELADA }

// Tipos de aviso: una reserva que me han cancelado, un anuncio nuevo de algo de mi lista de deseos, o un reporte
// mío que el administrador ha cerrado
@Serializable
// Los tres últimos se los crea el administrador desde el panel: anuncio retirado o borrado, y sin poder publicar
enum class TipoAviso {
    RESERVA_CANCELADA, DESEO_EN_VENTA, REPORTE_RESUELTO, REPORTE_DESCARTADO, ANUNCIO_RETIRADO, ANUNCIO_BORRADO, SIN_PUBLICAR, PRECIO_FAVORITO,
    CARATULA_APROBADA, CARATULA_RECHAZADA, DESEO_EN_BIBLIOTECA,
}

// Cómo va la petición de desbloqueo de una cuenta bloqueada (igual que en la API)
@Serializable
enum class EstadoPeticion { PENDIENTE, ACEPTADA, RECHAZADA }
