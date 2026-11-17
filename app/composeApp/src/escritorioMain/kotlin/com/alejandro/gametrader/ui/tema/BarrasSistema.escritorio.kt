package com.alejandro.gametrader.ui.tema

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.window.FrameWindowScope
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.platform.win32.WinDef

// La ventana de la app, para poder pintar su barra de título. La pone Main.kt
val LocalVentana = staticCompositionLocalOf<FrameWindowScope?> { null }

// En el ordenador, la "barra del sistema" es la barra de título de Windows: se pinta con el fondo de la app y en modo
// oscuro cuando la app lo está, para que no quede una franja blanca encima. Se mantiene la barra de Windows (y no
// una dibujada por la app) para no perder arrastrar, encajar a los lados, maximizar o el menú de la ventana
@Composable
actual fun AjustarBarrasSistema(modoOscuro: Boolean) {
    val ventana = LocalVentana.current?.window ?: return
    LaunchedEffect(ventana, modoOscuro) {
        pintarBarraTitulo(ventana, modoOscuro)
    }
}

// Atributos de DWM, la parte de Windows que dibuja el marco de las ventanas. Si no existen (Windows antiguo o
// otro sistema), Windows los ignora o la llamada falla sin más: la barra se queda como siempre
private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
private const val DWMWA_BORDER_COLOR = 34
private const val DWMWA_CAPTION_COLOR = 35
private const val DWMWA_TEXT_COLOR = 36

private interface Dwm : Library {
    @Suppress("FunctionName")
    fun DwmSetWindowAttribute(ventana: WinDef.HWND, atributo: Int, valor: Memory, tamano: Int): Int
}

private val dwm: Dwm? by lazy {
    if (!System.getProperty("os.name", "").startsWith("Windows")) null
    else runCatching { Native.load("dwmapi", Dwm::class.java) }.getOrNull()
}

private fun pintarBarraTitulo(ventana: java.awt.Window, modoOscuro: Boolean) {
    val api = dwm ?: return
    runCatching {
        val hwnd = WinDef.HWND(Native.getWindowPointer(ventana))
        val fondo = if (modoOscuro) FondoOscuro else FondoClaro
        val texto = if (modoOscuro) BlancoTexto else Negro
        api.DwmSetWindowAttribute(hwnd, DWMWA_USE_IMMERSIVE_DARK_MODE, entero(if (modoOscuro) 1 else 0), 4)
        api.DwmSetWindowAttribute(hwnd, DWMWA_CAPTION_COLOR, entero(colorWindows(fondo)), 4)
        api.DwmSetWindowAttribute(hwnd, DWMWA_BORDER_COLOR, entero(colorWindows(fondo)), 4)
        api.DwmSetWindowAttribute(hwnd, DWMWA_TEXT_COLOR, entero(colorWindows(texto)), 4)
    }
}

private fun entero(valor: Int) = Memory(4).apply { setInt(0, valor) }

// Windows guarda los colores como 0x00BBGGRR (al revés que Compose, que usa 0xAARRGGBB)
internal fun colorWindows(color: Color): Int {
    val argb = color.toArgb()
    val rojo = argb shr 16 and 0xFF
    val verde = argb shr 8 and 0xFF
    val azul = argb and 0xFF
    return (azul shl 16) or (verde shl 8) or rojo
}
