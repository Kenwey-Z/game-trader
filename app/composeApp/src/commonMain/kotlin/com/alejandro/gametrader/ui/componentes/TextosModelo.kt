package com.alejandro.gametrader.ui.componentes

import org.jetbrains.compose.resources.stringResource
import androidx.compose.runtime.Composable
import com.alejandro.gametrader.recursos.completitud_precintado
import com.alejandro.gametrader.recursos.completitud_completo
import com.alejandro.gametrader.recursos.completitud_con_caja
import com.alejandro.gametrader.recursos.completitud_suelto
import com.alejandro.gametrader.modelo.completitudDe
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.modelo.Completitud
import com.alejandro.gametrader.modelo.CategoriaReporte
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.EstadoOferta
import com.alejandro.gametrader.modelo.EstadoReporte
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.modelo.TipoReporte
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.reportar_app
import com.alejandro.gametrader.recursos.reportar_usuario
import com.alejandro.gametrader.recursos.reportar_anuncio
import com.alejandro.gametrader.recursos.tipo_reporte_app
import com.alejandro.gametrader.recursos.tipo_reporte_usuario
import com.alejandro.gametrader.recursos.tipo_reporte_anuncio
import com.alejandro.gametrader.recursos.estado_reporte_descartado
import com.alejandro.gametrader.recursos.estado_reporte_resuelto
import com.alejandro.gametrader.recursos.estado_reporte_en_revision
import com.alejandro.gametrader.recursos.estado_reporte_abierto
import com.alejandro.gametrader.recursos.categoria_otro
import com.alejandro.gametrader.recursos.categoria_sugerencia
import com.alejandro.gametrader.recursos.categoria_error
import com.alejandro.gametrader.recursos.categoria_suplantacion
import com.alejandro.gametrader.recursos.categoria_acoso
import com.alejandro.gametrader.recursos.categoria_spam
import com.alejandro.gametrader.recursos.categoria_contenido_inapropiado
import com.alejandro.gametrader.recursos.categoria_articulo_prohibido
import com.alejandro.gametrader.recursos.categoria_informacion_falsa
import com.alejandro.gametrader.recursos.categoria_reproduccion
import com.alejandro.gametrader.recursos.categoria_estafa
import com.alejandro.gametrader.recursos.caja_y_manual
import com.alejandro.gametrader.recursos.conservacion_aceptable
import com.alejandro.gametrader.recursos.conservacion_bueno
import com.alejandro.gametrader.recursos.conservacion_como_nuevo
import com.alejandro.gametrader.recursos.conservacion_muy_bueno
import com.alejandro.gametrader.recursos.conservacion_para_piezas
import com.alejandro.gametrader.recursos.conservacion_sin_abrir
import com.alejandro.gametrader.recursos.sin_caja_ni_manual
import com.alejandro.gametrader.recursos.solo_caja
import com.alejandro.gametrader.recursos.solo_manual
import com.alejandro.gametrader.recursos.estado_disponible
import com.alejandro.gametrader.recursos.estado_reservado
import com.alejandro.gametrader.recursos.estado_retirado
import com.alejandro.gametrader.recursos.estado_vendido
import com.alejandro.gametrader.recursos.oferta_aceptada
import com.alejandro.gametrader.recursos.oferta_cancelada
import com.alejandro.gametrader.recursos.oferta_contraoferta
import com.alejandro.gametrader.recursos.oferta_pendiente
import com.alejandro.gametrader.recursos.oferta_rechazada
import com.alejandro.gametrader.recursos.tipo_accesorio
import com.alejandro.gametrader.recursos.tipo_consola
import com.alejandro.gametrader.recursos.tipo_juego
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.StringResource

// Traducen los valores del modelo a sus textos en los recursos de idioma

fun EstadoConservacion.texto(): StringResource = when (this) {
    EstadoConservacion.SIN_ABRIR -> Res.string.conservacion_sin_abrir
    EstadoConservacion.COMO_NUEVO -> Res.string.conservacion_como_nuevo
    EstadoConservacion.MUY_BUENO -> Res.string.conservacion_muy_bueno
    EstadoConservacion.BUENO -> Res.string.conservacion_bueno
    EstadoConservacion.ACEPTABLE -> Res.string.conservacion_aceptable
    EstadoConservacion.PARA_PIEZAS -> Res.string.conservacion_para_piezas
}

// Resume en un texto si trae caja, manual, las dos cosas o ninguna
fun textoCajaManual(incluyeCaja: Boolean, incluyeManual: Boolean): StringResource = when {
    incluyeCaja && incluyeManual -> Res.string.caja_y_manual
    incluyeCaja -> Res.string.solo_caja
    incluyeManual -> Res.string.solo_manual
    else -> Res.string.sin_caja_ni_manual
}

fun TipoProducto.texto(): StringResource = when (this) {
    TipoProducto.CONSOLA -> Res.string.tipo_consola
    TipoProducto.JUEGO -> Res.string.tipo_juego
    TipoProducto.ACCESORIO -> Res.string.tipo_accesorio
}

fun EstadoAnuncio.texto(): StringResource = when (this) {
    EstadoAnuncio.DISPONIBLE -> Res.string.estado_disponible
    EstadoAnuncio.RESERVADO -> Res.string.estado_reservado
    EstadoAnuncio.VENDIDO -> Res.string.estado_vendido
    EstadoAnuncio.RETIRADO -> Res.string.estado_retirado
}

fun EstadoOferta.texto(): StringResource = when (this) {
    EstadoOferta.PENDIENTE -> Res.string.oferta_pendiente
    EstadoOferta.CONTRAOFERTA -> Res.string.oferta_contraoferta
    EstadoOferta.CANCELADA -> Res.string.oferta_cancelada
    EstadoOferta.ACEPTADA -> Res.string.oferta_aceptada
    EstadoOferta.RECHAZADA -> Res.string.oferta_rechazada
}

// Fecha en formato día/mes/año, como se escribe en España y en Galicia
fun formatearFecha(fecha: LocalDateTime): String {
    val dia = fecha.day.toString().padStart(2, '0')
    val mes = fecha.month.ordinal.plus(1).toString().padStart(2, '0')
    return "$dia/$mes/${fecha.year}"
}

// Hora en formato de 24 horas (17:05), para los mensajes del chat
fun formatearHora(fecha: LocalDateTime): String =
    fecha.hour.toString().padStart(2, '0') + ":" + fecha.minute.toString().padStart(2, '0')

fun CategoriaReporte.texto(): StringResource = when (this) {
    CategoriaReporte.ESTAFA -> Res.string.categoria_estafa
    CategoriaReporte.REPRODUCCION_NO_DECLARADA -> Res.string.categoria_reproduccion
    CategoriaReporte.INFORMACION_FALSA -> Res.string.categoria_informacion_falsa
    CategoriaReporte.ARTICULO_PROHIBIDO -> Res.string.categoria_articulo_prohibido
    CategoriaReporte.CONTENIDO_INAPROPIADO -> Res.string.categoria_contenido_inapropiado
    CategoriaReporte.SPAM -> Res.string.categoria_spam
    CategoriaReporte.ACOSO -> Res.string.categoria_acoso
    CategoriaReporte.SUPLANTACION_IDENTIDAD -> Res.string.categoria_suplantacion
    CategoriaReporte.ERROR -> Res.string.categoria_error
    CategoriaReporte.SUGERENCIA -> Res.string.categoria_sugerencia
    CategoriaReporte.OTRO -> Res.string.categoria_otro
}

fun EstadoReporte.texto(): StringResource = when (this) {
    EstadoReporte.ABIERTO -> Res.string.estado_reporte_abierto
    EstadoReporte.EN_REVISION -> Res.string.estado_reporte_en_revision
    EstadoReporte.RESUELTO -> Res.string.estado_reporte_resuelto
    EstadoReporte.DESCARTADO -> Res.string.estado_reporte_descartado
}

fun TipoReporte.texto(): StringResource = when (this) {
    TipoReporte.ANUNCIO -> Res.string.tipo_reporte_anuncio
    TipoReporte.USUARIO -> Res.string.tipo_reporte_usuario
    TipoReporte.APP -> Res.string.tipo_reporte_app
}

// Título del formulario para reportar según lo que se reporta
fun TipoReporte.tituloFormulario(): StringResource = when (this) {
    TipoReporte.ANUNCIO -> Res.string.reportar_anuncio
    TipoReporte.USUARIO -> Res.string.reportar_usuario
    TipoReporte.APP -> Res.string.reportar_app
}

fun Completitud.texto(): StringResource = when (this) {
    Completitud.SUELTO -> Res.string.completitud_suelto
    Completitud.CON_CAJA -> Res.string.completitud_con_caja
    Completitud.COMPLETO -> Res.string.completitud_completo
    Completitud.PRECINTADO -> Res.string.completitud_precintado
}

// La línea de la ficha retro en las tarjetas: "Completo (CIB) · PAL España". Sin región, solo la completitud
@Composable
fun textoFichaRetro(conservacion: EstadoConservacion, incluyeCaja: Boolean, incluyeManual: Boolean, region: RegionJuego?): String {
    val completitud = stringResource(completitudDe(conservacion, incluyeCaja, incluyeManual).texto())
    return region?.let { completitud + " · " + stringResource(it.texto()) } ?: completitud
}
