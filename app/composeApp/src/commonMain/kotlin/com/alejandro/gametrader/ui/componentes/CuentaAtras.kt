package com.alejandro.gametrader.ui.componentes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private const val SEGUNDOS_DIA = 86_400L

// Los segundos que quedan de una cuenta atrás que empieza en [segundos] y baja sola. Se mide con el reloj monótono
// del sistema y no con la hora del móvil, así que funciona aunque el reloj del móvil esté mal
@Composable
fun segundosRestantes(segundos: Long): Long {
    var quedan by remember(segundos) { mutableLongStateOf(segundos.coerceAtLeast(0)) }
    LaunchedEffect(segundos) {
        val fin = TimeSource.Monotonic.markNow() + segundos.seconds
        while (quedan > 0) {
            delay(250)
            val milisegundos = -fin.elapsedNow().inWholeMilliseconds
            quedan = ((milisegundos + 999) / 1000).coerceAtLeast(0)
        }
    }
    return quedan
}

// "2 d 04:13:09" o, si queda menos de un día, "04:13:09". Con espacios que no se parten, para que no se corte en dos líneas
fun formatearCuentaAtras(segundos: Long): String {
    val total = segundos.coerceAtLeast(0)
    val dias = total / SEGUNDOS_DIA
    val horas = total % SEGUNDOS_DIA / 3600
    val minutos = total % 3600 / 60
    val reloj = "${dosCifras(horas)}:${dosCifras(minutos)}:${dosCifras(total % 60)}"
    return if (dias > 0) "$dias d $reloj" else reloj
}

private fun dosCifras(numero: Long) = numero.toString().padStart(2, '0')
