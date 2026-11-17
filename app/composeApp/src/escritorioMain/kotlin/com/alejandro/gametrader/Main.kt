package com.alejandro.gametrader

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.app_nombre
import com.alejandro.gametrader.recursos.icono_app
import com.alejandro.gametrader.ui.tema.LocalVentana
import io.github.vinceglb.filekit.FileKit
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import java.awt.Dimension

// El contenedor se crea una sola vez, al abrir la app
private val contenedor by lazy { ContenedorApp.crear() }

// Punto de entrada en el ordenador: la app compartida en una ventana. Empieza con el tamaño de una tablet; al
// agrandarla, la app se adapta igual que en una tablet (por ejemplo, el catálogo en cuadrícula)
fun main() {
    // FileKit guarda en su carpeta lo que necesita al elegir archivos
    FileKit.init(appId = "GameTrader")
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = stringResource(Res.string.app_nombre),
            icon = painterResource(Res.drawable.icono_app),
            state = rememberWindowState(width = 1000.dp, height = 780.dp),
        ) {
            window.minimumSize = Dimension(420, 600)
            // La app pinta la barra de título de la ventana con sus colores (ver BarrasSistema.escritorio.kt)
            CompositionLocalProvider(LocalVentana provides this) {
                App(contenedor)
            }
        }
    }
}
