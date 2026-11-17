package com.alejandro.gametrader.modelo

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

// Motivos de un reporte. Cada tipo admite solo algunos (ver TipoReporte), igual que en la API
@Serializable
enum class CategoriaReporte {
    ESTAFA, REPRODUCCION_NO_DECLARADA, INFORMACION_FALSA, ARTICULO_PROHIBIDO, CONTENIDO_INAPROPIADO, SPAM,
    ACOSO, SUPLANTACION_IDENTIDAD, ERROR, SUGERENCIA, OTRO,
}

// Qué se reporta y, en el orden en que salen en el desplegable, qué motivos admite cada uno
@Serializable
enum class TipoReporte(val categorias: List<CategoriaReporte>) {
    ANUNCIO(
        listOf(
            CategoriaReporte.ESTAFA, CategoriaReporte.REPRODUCCION_NO_DECLARADA, CategoriaReporte.INFORMACION_FALSA,
            CategoriaReporte.ARTICULO_PROHIBIDO, CategoriaReporte.CONTENIDO_INAPROPIADO, CategoriaReporte.SPAM, CategoriaReporte.OTRO,
        ),
    ),
    USUARIO(
        listOf(
            CategoriaReporte.ACOSO, CategoriaReporte.ESTAFA, CategoriaReporte.SUPLANTACION_IDENTIDAD, CategoriaReporte.SPAM,
            CategoriaReporte.OTRO,
        ),
    ),
    APP(listOf(CategoriaReporte.ERROR, CategoriaReporte.SUGERENCIA, CategoriaReporte.OTRO)),
}

@Serializable
enum class EstadoReporte { ABIERTO, EN_REVISION, RESUELTO, DESCARTADO }

// Un reporte mío, tal como lo devuelve la API. "sobre" es el título del anuncio o el @usuario reportado
@Serializable
data class Reporte(
    val id: Long,
    val tipo: TipoReporte,
    val categoria: CategoriaReporte,
    val asunto: String,
    val descripcion: String? = null,
    val estado: EstadoReporte,
    val fecha: LocalDateTime,
    val numeroFotos: Int = 0,
    val sobre: String? = null,
    // Lo que contesta el soporte al cerrarlo
    val respuesta: String? = null,
)
