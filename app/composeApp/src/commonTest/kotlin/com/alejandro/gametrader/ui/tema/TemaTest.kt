package com.alejandro.gametrader.ui.tema

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// El neumorfismo pone todo del color del fondo, así que lo importante es que los textos se sigan leyendo: los textos
// principales y los secundarios tienen que pasar del contraste mínimo de accesibilidad (4,5:1) en los dos modos
class TemaTest {

    private val minimo = 4.5f

    @Test
    fun el_contraste_va_del_negro_sobre_blanco_al_mismo_color() {
        assertEquals(21f, contraste(Color.Black, Color.White), 0.01f)
        assertEquals(1f, contraste(FondoClaro, FondoClaro), 0.01f)
    }

    @Test
    fun los_textos_se_leen_sobre_el_fondo_claro() {
        assertTrue(contraste(Negro, FondoClaro) >= minimo)
        assertTrue(contraste(GrisTextoClaro, FondoClaro) >= minimo)
        assertTrue(contraste(RojoErrorClaro, FondoClaro) >= minimo)
    }

    @Test
    fun los_textos_se_leen_sobre_el_fondo_oscuro() {
        assertTrue(contraste(BlancoTexto, FondoOscuro) >= minimo)
        assertTrue(contraste(GrisTextoOscuro, FondoOscuro) >= minimo)
        assertTrue(contraste(RojoErrorOscuro, FondoOscuro) >= minimo)
    }

    @Test
    fun la_luz_y_la_sombra_se_distinguen_del_fondo() {
        // Si la luz o la sombra fueran casi del color del fondo, no se vería el relieve
        assertTrue(contraste(LuzClara, FondoClaro) > 1.1f && contraste(SombraClara, FondoClaro) > 1.4f)
        assertTrue(contraste(LuzOscura, FondoOscuro) > 1.1f && contraste(SombraOscura, FondoOscuro) > 1.1f)
    }
}
