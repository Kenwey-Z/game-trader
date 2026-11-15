package com.alejandro.gametrader.ui.componentes

import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.EstadoOferta
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.recursos.Res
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
