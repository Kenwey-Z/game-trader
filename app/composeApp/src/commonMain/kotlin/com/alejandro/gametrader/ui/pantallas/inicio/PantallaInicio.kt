package com.alejandro.gametrader.ui.pantallas.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.datos.anunciosPrueba
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.app_name
import com.alejandro.gametrader.ui.componentes.TarjetaAnuncio
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import org.jetbrains.compose.resources.stringResource

// Catálogo de anuncios. De momento con datos de prueba: en la fase 4 se cargan de la API
@Composable
fun PantallaInicio() {
    val margenSuperior = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = margenSuperior + 16.dp,
            bottom = espacioInferiorMenu(),
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        items(anunciosPrueba, key = { it.id }) { anuncio ->
            TarjetaAnuncio(anuncio)
        }
    }
}
