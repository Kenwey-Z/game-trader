package com.alejandro.gametrader

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.Idioma
import com.alejandro.gametrader.datos.Tema
import com.alejandro.gametrader.ui.componentes.AvisoConexion
import com.alejandro.gametrader.ui.componentes.ConfigurarCargadorImagenes
import com.alejandro.gametrader.ui.navegacion.NavegacionAcceso
import com.alejandro.gametrader.ui.navegacion.NavegacionPrincipal
import com.alejandro.gametrader.ui.plataforma.CON_RATON
import com.alejandro.gametrader.ui.plataforma.ConIdioma
import com.alejandro.gametrader.ui.tema.AjustarBarrasSistema
import com.alejandro.gametrader.ui.tema.GameTraderTema

// Ancho máximo del contenido en pantallas muy anchas
private val ANCHO_MAXIMO_CONTENIDO = 1200.dp

// Raíz de la app, común a Android, iOS y el ordenador. Aplica el tema elegido en Ajustes y, según haya sesión
// o no, muestra el login o la app con su menú flotante
@Composable
fun App(contenedor: ContenedorApp) {
    CompositionLocalProvider(LocalContenedor provides contenedor) {
        ConfigurarCargadorImagenes(contenedor.api.cliente)
        val preferencias by contenedor.preferencias.preferencias.collectAsStateWithLifecycle()
        val sesion by contenedor.sesion.estado.collectAsStateWithLifecycle()

        val modoOscuro = when (preferencias?.tema) {
            Tema.CLARO -> false
            Tema.OSCURO -> true
            else -> isSystemInDarkTheme()
        }

        // Idioma elegido en Ajustes; null es el del sistema
        val idioma = when (preferencias?.idioma) {
            Idioma.CASTELLANO -> "es"
            Idioma.GALLEGO -> "gl"
            else -> null
        }

        // La navegación se crea aquí, fuera de ConIdioma: en el ordenador y en iOS, cambiar el idioma vuelve a dibujar la
        // app entera, y así no se pierde en qué pantalla se estaba (por ejemplo, Ajustes). Se crea una nueva con cada
        // sesión, para que al volver a entrar no se abra la pantalla en la que se cerró la anterior
        val usuarioId = (sesion as? EstadoSesion.Iniciada)?.usuario?.id
        val navegadorPrincipal = key(usuarioId) { rememberNavController() }

        AjustarBarrasSistema(modoOscuro)
        ConIdioma(idioma) {
            GameTraderTema(modoOscuro = modoOscuro) {
                // Surface (y no un Box con fondo) para que todos los textos tomen el color que contrasta con el fondo
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) {
                        // En pantallas muy anchas (el ordenador a pantalla completa) el contenido no se estira de borde a
                        // borde: va en una columna centrada de ANCHO_MAXIMO_CONTENIDO como mucho, y el fondo cubre el resto.
                        // En el móvil y en la tablet no se nota, porque no llegan a ese ancho. En el ordenador con la sesión
                        // iniciada no hace falta: el menú lateral ocupa la izquierda y la navegación limita el contenido
                        val sinLimite = CON_RATON && sesion is EstadoSesion.Iniciada
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .then(if (sinLimite) Modifier else Modifier.widthIn(max = ANCHO_MAXIMO_CONTENIDO))
                                .fillMaxWidth()
                                .align(Alignment.TopCenter),
                        ) {
                            when (val estado = sesion) {
                                // Mientras se leen las preferencias guardadas (un instante al arrancar) se ve solo el fondo
                                EstadoSesion.Cargando -> Unit
                                is EstadoSesion.SinSesion -> NavegacionAcceso(estado.motivo)
                                is EstadoSesion.Iniciada -> NavegacionPrincipal(navegadorPrincipal)
                            }
                        }
                        // Encima de todo, el aviso de "sin internet" o "servidor apagado"
                        AvisoConexion(Modifier.align(Alignment.TopCenter))
                    }
                }
            }
        }
    }
}
