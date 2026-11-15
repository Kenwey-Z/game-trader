package com.alejandro.gametrader.ui.navegacion

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.alejandro.gametrader.datos.remoto.MotivoCierreSesion
import com.alejandro.gametrader.ui.pantallas.acceso.PantallaConfirmarEmail
import com.alejandro.gametrader.ui.pantallas.acceso.PantallaLogin
import com.alejandro.gametrader.ui.pantallas.acceso.PantallaRegistro
import com.alejandro.gametrader.ui.pantallas.ajustes.PantallaAjustes

// Navegación cuando no hay sesión: login, registro, el código de confirmación del email y ajustes
// (para configurar el servidor)
@Composable
fun NavegacionAcceso(motivoCierre: MotivoCierreSesion?) {
    val navegador = rememberNavController()
    NavHost(navController = navegador, startDestination = RutaLogin) {
        composable<RutaLogin> {
            PantallaLogin(
                motivoCierre = motivoCierre,
                alIrARegistro = { navegador.navigate(RutaRegistro) { launchSingleTop = true } },
                alIrAAjustes = { navegador.navigate(RutaAjustes) },
                alConfirmarEmail = { email -> navegador.navigate(RutaConfirmarEmail(email)) },
            )
        }
        composable<RutaRegistro> {
            PantallaRegistro(
                alIrALogin = { navegador.popBackStack() },
                alIrAAjustes = { navegador.navigate(RutaAjustes) },
                alConfirmarEmail = { email -> navegador.navigate(RutaConfirmarEmail(email)) },
            )
        }
        composable<RutaConfirmarEmail> { entrada -> PantallaConfirmarEmail(entrada.toRoute<RutaConfirmarEmail>().email) }
        composable<RutaAjustes> { PantallaAjustes(alVolver = { navegador.popBackStack() }) }
    }
}
