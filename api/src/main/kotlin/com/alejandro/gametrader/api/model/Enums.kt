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

// Tipos de aviso: una reserva que me han cancelado, un anuncio nuevo de algo de mi lista de deseos, o que el
// administrador ha cerrado un reporte mío (resuelto o descartado)
// ANUNCIO_RETIRADO, ANUNCIO_BORRADO y SIN_PUBLICAR se los crea el panel al usuario sancionado. DESEO_EN_BIBLIOTECA:
// alguien ha añadido a su biblioteca (y acepta ofertas) algo de mi lista de deseos
enum class TipoAviso {
    RESERVA_CANCELADA, DESEO_EN_VENTA, REPORTE_RESUELTO, REPORTE_DESCARTADO, ANUNCIO_RETIRADO, ANUNCIO_BORRADO, SIN_PUBLICAR, PRECIO_FAVORITO,
    CARATULA_APROBADA, CARATULA_RECHAZADA, DESEO_EN_BIBLIOTECA,
}

// Motivos de un reporte. Cada tipo de reporte admite solo algunos (ver TipoReporte)
enum class CategoriaReporte {
    ESTAFA, REPRODUCCION_NO_DECLARADA, INFORMACION_FALSA, ARTICULO_PROHIBIDO, CONTENIDO_INAPROPIADO, SPAM,
    ACOSO, SUPLANTACION_IDENTIDAD, ERROR, SUGERENCIA, OTRO,
}

// Qué se reporta (un anuncio, un usuario o un problema de la app) y qué motivos admite cada uno
enum class TipoReporte(val categorias: Set<CategoriaReporte>) {
    ANUNCIO(
        setOf(
            CategoriaReporte.ESTAFA, CategoriaReporte.REPRODUCCION_NO_DECLARADA, CategoriaReporte.INFORMACION_FALSA,
            CategoriaReporte.ARTICULO_PROHIBIDO, CategoriaReporte.CONTENIDO_INAPROPIADO, CategoriaReporte.SPAM, CategoriaReporte.OTRO,
        ),
    ),
    USUARIO(
        setOf(
            CategoriaReporte.ACOSO, CategoriaReporte.ESTAFA, CategoriaReporte.SUPLANTACION_IDENTIDAD, CategoriaReporte.SPAM,
            CategoriaReporte.OTRO,
        ),
    ),
    APP(setOf(CategoriaReporte.ERROR, CategoriaReporte.SUGERENCIA, CategoriaReporte.OTRO)),
}

// Abierto al crearlo; el administrador lo pasa a en revisión y lo cierra como resuelto o descartado
enum class EstadoReporte { ABIERTO, EN_REVISION, RESUELTO, DESCARTADO }

// Estado de una petición de desbloqueo: pendiente hasta que el administrador la acepta (y desbloquea) o la rechaza
enum class EstadoPeticion { PENDIENTE, ACEPTADA, RECHAZADA }
