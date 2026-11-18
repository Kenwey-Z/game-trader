package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.alejandro.gametrader.ui.plataforma.CON_RATON
import kotlinx.coroutines.launch

// Deslizar hacia abajo para recargar. El círculo de carga se ve mientras dura [alRecargar], que espera a
// que lleguen los datos nuevos; mientras tanto se siguen viendo los de antes
@Composable
fun ZonaRecargable(alRecargar: suspend () -> Unit, modifier: Modifier = Modifier, contenido: @Composable BoxScope.() -> Unit) {
    val ambito = rememberCoroutineScope()
    var recargando by remember { mutableStateOf(false) }
    DeslizarParaRecargar(
        recargando = recargando,
        alRecargar = {
            ambito.launch {
                recargando = true
                try {
                    alRecargar()
                } finally {
                    recargando = false
                }
            }
        },
        modifier = modifier,
        contenido = contenido,
    )
}

// El gesto de deslizar para recargar, con el estado de la carga controlado desde fuera (por ejemplo, el ViewModel).
// Solo en pantallas táctiles: en el ordenador no existe ese gesto, y con el touchpad o arrastrando con el ratón el
// círculo se quedaba a medias arriba, como si la app intentara actualizarse. Allí las pantallas se ponen al día solas
// al volver a ellas
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeslizarParaRecargar(
    recargando: Boolean,
    alRecargar: () -> Unit,
    modifier: Modifier = Modifier,
    contenido: @Composable BoxScope.() -> Unit,
) {
    if (CON_RATON) {
        Box(modifier.fillMaxSize(), content = contenido)
    } else {
        PullToRefreshBox(isRefreshing = recargando, onRefresh = alRecargar, modifier = modifier.fillMaxSize(), content = contenido)
    }
}
