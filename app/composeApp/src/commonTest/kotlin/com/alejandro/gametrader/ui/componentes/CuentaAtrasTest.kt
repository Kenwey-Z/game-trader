package com.alejandro.gametrader.ui.componentes

import kotlin.test.Test
import kotlin.test.assertEquals

// Cómo se escribe lo que falta de una sanción temporal
class CuentaAtrasTest {

    @Test
    fun `con mas de un dia se ponen los dias delante`() {
        assertEquals("2 d 04:13:09", formatearCuentaAtras(2 * 86_400L + 4 * 3600 + 13 * 60 + 9))
    }

    @Test
    fun `con menos de un dia solo horas minutos y segundos`() {
        assertEquals("00:00:59", formatearCuentaAtras(59))
        assertEquals("23:59:59", formatearCuentaAtras(86_399))
        assertEquals("00:00:00", formatearCuentaAtras(-5))
    }
}
