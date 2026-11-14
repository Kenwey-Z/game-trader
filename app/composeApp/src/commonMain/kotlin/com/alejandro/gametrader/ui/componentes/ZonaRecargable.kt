package com.alejandro.gametrader.ui.componentes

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
import kotlinx.coroutines.launch

// Deslizar hacia abajo para recargar. El círculo de carga se ve mientras dura [alRecargar], que espera a
// que lleguen los datos nuevos; mientras tanto se siguen viendo los de antes
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZonaRecargable(alRecargar: suspend () -> Unit, modifier: Modifier = Modifier, contenido: @Composable BoxScope.() -> Unit) {
    val ambito = rememberCoroutineScope()
    var recargando by remember { mutableStateOf(false) }
    PullToRefreshBox(
        isRefreshing = recargando,
        onRefresh = {
            ambito.launch {
                recargando = true
                try {
                    alRecargar()
                } finally {
                    recargando = false
                }
            }
        },
        modifier = modifier.fillMaxSize(),
        content = contenido,
    )
}
