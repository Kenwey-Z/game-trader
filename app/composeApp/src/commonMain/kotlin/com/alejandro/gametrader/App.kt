package com.alejandro.gametrader

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.alejandro.gametrader.ui.tema.FondoCristal
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.Idioma
import com.alejandro.gametrader.datos.Tema
import com.alejandro.gametrader.ui.plataforma.ConIdioma
import com.alejandro.gametrader.ui.componentes.ConfigurarCargadorImagenes
import com.alejandro.gametrader.ui.navegacion.NavegacionAcceso
import com.alejandro.gametrader.ui.navegacion.NavegacionPrincipal
import com.alejandro.gametrader.ui.tema.AjustarBarrasSistema
import com.alejandro.gametrader.ui.tema.GameTraderTema

// Raíz de la app, común a Android e iOS. Aplica el tema elegido en Ajustes y, según haya sesión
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

        AjustarBarrasSistema(modoOscuro)
        ConIdioma(idioma) {
            GameTraderTema(modoOscuro = modoOscuro) {
                // Surface (y no un Box con fondo) para que todos los textos tomen el color que contrasta con el fondo.
                // Es transparente: el fondo es el degradado del estilo cristal
                FondoCristal {
                    Surface(Modifier.fillMaxSize(), color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) {
                        when (val estado = sesion) {
                            // Mientras se leen las preferencias guardadas (un instante al arrancar) se ve solo el fondo
                            EstadoSesion.Cargando -> Unit
                            is EstadoSesion.SinSesion -> NavegacionAcceso(estado.motivo)
                            is EstadoSesion.Iniciada -> NavegacionPrincipal()
                        }
                    }
                }
            }
        }
    }
}
