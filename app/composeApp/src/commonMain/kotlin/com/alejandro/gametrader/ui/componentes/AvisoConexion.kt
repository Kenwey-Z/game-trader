package com.alejandro.gametrader.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.datos.remoto.EstadoConexion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.error_servidor_apagado
import com.alejandro.gametrader.recursos.error_sin_conexion
import com.alejandro.gametrader.recursos.reintentar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

// Cada cuánto se vuelve a mirar si el servidor responde mientras se ve el aviso
const val INTERVALO_COMPROBAR_CONEXION_MS = 5_000L

// Aviso fijo arriba cuando no se puede hablar con el servidor: dice si es que no hay internet o que el servidor
// está apagado, tiene "Reintentar" y lo comprueba solo cada pocos segundos. En cuanto vuelve, desaparece
@Composable
fun AvisoConexion(modifier: Modifier = Modifier) {
    val api = LocalContenedor.current.api
    val estado by api.conexion.collectAsStateWithLifecycle()
    val ambito = rememberCoroutineScope()

    LaunchedEffect(estado) {
        while (estado != EstadoConexion.CONECTADO) {
            delay(INTERVALO_COMPROBAR_CONEXION_MS)
            api.comprobarConexion()
        }
    }

    AnimatedVisibility(visible = estado != EstadoConexion.CONECTADO, enter = expandVertically(), exit = shrinkVertically(), modifier = modifier) {
        val sinInternet = estado == EstadoConexion.SIN_INTERNET
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
            elevation = CardDefaults.cardElevation(ELEVACION_TARJETA),
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (sinInternet) Icons.Outlined.WifiOff else Icons.Outlined.CloudOff, contentDescription = null)
                Text(
                    stringResource(if (sinInternet) Res.string.error_sin_conexion else Res.string.error_servidor_apagado),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                )
                TextButton(onClick = { ambito.launch { api.comprobarConexion() } }) { Text(stringResource(Res.string.reintentar)) }
            }
        }
    }
}
