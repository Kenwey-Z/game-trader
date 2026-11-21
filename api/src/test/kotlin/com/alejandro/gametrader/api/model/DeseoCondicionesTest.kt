package com.alejandro.gametrader.api.model

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Condiciones de un deseo: región (PAL acepta la PAL española), completitud mínima y precio máximo. Sin condiciones,
// cualquier copia vale
class DeseoCondicionesTest {

    private val usuario = Usuario(nombre = "Marcos", nombreUsuario = "marcos", email = "marcos@test.com", contrasenaHash = "x", id = 3)
    private val nes = Plataforma(nombre = "NES", fabricante = "Nintendo", anioLanzamiento = 1983, id = 1)
    private val producto = Producto(titulo = "Super Mario Bros. 3", tipo = TipoProducto.JUEGO, plataforma = nes, id = 5)

    private fun deseo(region: RegionJuego? = null, minima: Completitud? = null, maximo: String? = null) =
        Deseo(usuario, producto, region = region, completitudMinima = minima, precioMaximo = maximo?.let(::BigDecimal))

    @Test
    fun `sin condiciones cualquier copia lo cumple`() {
        assertTrue(deseo().loCumple(null, Completitud.SUELTO, BigDecimal("999.00")))
    }

    @Test
    fun `la region tiene que coincidir y PAL acepta la PAL española`() {
        assertTrue(deseo(region = RegionJuego.PAL).loCumple(RegionJuego.PAL, Completitud.SUELTO, null))
        assertTrue(deseo(region = RegionJuego.PAL).loCumple(RegionJuego.PAL_ESP, Completitud.SUELTO, null))
        assertFalse(deseo(region = RegionJuego.PAL_ESP).loCumple(RegionJuego.PAL, Completitud.SUELTO, null))
        assertFalse(deseo(region = RegionJuego.NTSC_J).loCumple(null, Completitud.SUELTO, null))
    }

    @Test
    fun `la completitud es un minimo`() {
        val conCaja = deseo(minima = Completitud.CON_CAJA)
        assertFalse(conCaja.loCumple(null, Completitud.SUELTO, null))
        assertTrue(conCaja.loCumple(null, Completitud.CON_CAJA, null))
        assertTrue(conCaja.loCumple(null, Completitud.PRECINTADO, null))
    }

    @Test
    fun `el precio maximo incluye el propio limite y no se mira sin precio`() {
        val hasta30 = deseo(maximo = "30.00")
        assertTrue(hasta30.loCumple(null, Completitud.SUELTO, BigDecimal("30")))
        assertFalse(hasta30.loCumple(null, Completitud.SUELTO, BigDecimal("30.01")))
        assertTrue(hasta30.loCumple(null, Completitud.SUELTO, null))
    }
}
