package com.alejandro.gametrader.ui.componentes

import com.alejandro.gametrader.modelo.EstadoConservacion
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
