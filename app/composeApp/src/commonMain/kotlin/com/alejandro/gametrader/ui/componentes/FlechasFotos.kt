package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.foto_anterior
import com.alejandro.gametrader.recursos.foto_siguiente
import com.alejandro.gametrader.ui.plataforma.CON_RATON
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

// Flechas a los lados de unas fotos deslizables para pasarlas con el ratón. Solo en el ordenador (CON_RATON) y
// con más de una foto; la de la izquierda no sale en la primera foto ni la de la derecha en la última. Fondo
// oscuro y flecha blanca, para que se vean encima de cualquier foto
@Composable
fun BoxScope.FlechasFotos(paginas: PagerState) {
    if (!CON_RATON || paginas.pageCount < 2) return
    val ambito = rememberCoroutineScope()
    val colores = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.5f), contentColor = Color.White)
    if (paginas.currentPage > 0) {
        IconButton(
            onClick = { ambito.launch { paginas.animateScrollToPage(paginas.currentPage - 1) } },
            colors = colores,
            modifier = Modifier.align(Alignment.CenterStart).padding(8.dp),
        ) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = stringResource(Res.string.foto_anterior))
        }
    }
    if (paginas.currentPage < paginas.pageCount - 1) {
        IconButton(
            onClick = { ambito.launch { paginas.animateScrollToPage(paginas.currentPage + 1) } },
            colors = colores,
            modifier = Modifier.align(Alignment.CenterEnd).padding(8.dp),
        ) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = stringResource(Res.string.foto_siguiente))
        }
    }
}
