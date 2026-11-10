package com.alejandro.gametrader.ui.componentes

import kotlin.math.abs
import kotlin.math.roundToLong

// Escribe un importe con dos decimales y coma decimal, como se escribe en España: 1234.5 -> "1.234,50"
fun formatearImporte(importe: Double): String {
    val centimos = (abs(importe) * 100).roundToLong()
    val euros = (centimos / 100).toString().reversed().chunked(3).joinToString(".").reversed()
    val decimales = (centimos % 100).toString().padStart(2, '0')
    val signo = if (importe < 0) "-" else ""
    return "$signo$euros,$decimales"
}
