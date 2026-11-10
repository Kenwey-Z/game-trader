package com.alejandro.gametrader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.nav_buzon
import com.alejandro.gametrader.recursos.nav_favoritos
import com.alejandro.gametrader.recursos.nav_perfil
import com.alejandro.gametrader.recursos.nav_vender
import com.alejandro.gametrader.ui.navegacion.EncogimientoMenu
import com.alejandro.gametrader.ui.navegacion.MenuFlotante
import com.alejandro.gametrader.ui.navegacion.RutaBuzon
import com.alejandro.gametrader.ui.navegacion.RutaFavoritos
import com.alejandro.gametrader.ui.navegacion.RutaInicio
import com.alejandro.gametrader.ui.navegacion.RutaPerfil
import com.alejandro.gametrader.ui.navegacion.RutaVender
import com.alejandro.gametrader.ui.navegacion.Seccion
import com.alejandro.gametrader.ui.pantallas.inicio.PantallaInicio
import com.alejandro.gametrader.ui.pantallas.proximamente.PantallaProximamente
import com.alejandro.gametrader.ui.tema.GameTraderTema
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

private const val OPACIDAD_FRANJA_ESTADO = 0.92f

// Raíz de la app, común a Android e iOS: el tema, la navegación entre pantallas y el menú flotante
@Composable
fun App() {
    GameTraderTema(modoOscuro = isSystemInDarkTheme()) {
        val navegador = rememberNavController()
        val estadoHaze = rememberHazeState()
        val encogimiento = remember { EncogimientoMenu() }
        val entradaActual by navegador.currentBackStackEntryAsState()
        val destino = entradaActual?.destination

        // La sección activa es la del menú cuya ruta coincide con la pantalla actual. En las pantallas
        // secundarias (detalle, formularios, ajustes) no hay ninguna, y el menú se oculta
        val seccionActual = Seccion.entries.firstOrNull { seccion ->
            destino?.hierarchy?.any { it.hasRoute(seccion.ruta::class) } == true
        }
        LaunchedEffect(destino) { encogimiento.restablecer() }

        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .nestedScroll(encogimiento),
        ) {
            NavHost(
                navController = navegador,
                startDestination = RutaInicio,
                // Toda la pantalla es la fuente del desenfoque que se ve a través del menú
                modifier = Modifier.fillMaxSize().hazeSource(estadoHaze),
            ) {
                composable<RutaInicio> { PantallaInicio() }
                composable<RutaFavoritos> { PantallaProximamente(Res.string.nav_favoritos) }
                composable<RutaVender> { PantallaProximamente(Res.string.nav_vender) }
                composable<RutaBuzon> { PantallaProximamente(Res.string.nav_buzon) }
                composable<RutaPerfil> { PantallaProximamente(Res.string.nav_perfil) }
            }

            // Franja bajo la barra de estado: el contenido pasa por debajo sin mezclarse con la hora y los iconos
            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = OPACIDAD_FRANJA_ESTADO)),
            )

            AnimatedVisibility(
                visible = seccionActual != null,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                MenuFlotante(
                    seccionActual = seccionActual,
                    estadoHaze = estadoHaze,
                    encogido = encogimiento.encogido,
                    alPulsar = { seccion -> navegador.irASeccion(seccion) },
                )
            }
        }
    }
}

// Cambia de sección conservando el estado de cada una (scroll, filtros...) y sin apilar pantallas repetidas
private fun NavHostController.irASeccion(seccion: Seccion) {
    navigate(seccion.ruta) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
