package com.alejandro.gametrader.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.R
import com.alejandro.gametrader.model.Anuncio
import com.alejandro.gametrader.model.EstadoConservacion

@Composable
fun TarjetaAnuncio(anuncio: Anuncio, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = anuncio.titulo,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = anuncio.plataforma,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(anuncio.estadoConservacion.texto()),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = stringResource(textoCajaManual(anuncio)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(R.string.precio, anuncio.precio),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// Traduce cada estado a su texto de strings.xml
@StringRes
fun EstadoConservacion.texto(): Int = when (this) {
    EstadoConservacion.SIN_ABRIR -> R.string.estado_sin_abrir
    EstadoConservacion.COMO_NUEVO -> R.string.estado_como_nuevo
    EstadoConservacion.MUY_BUENO -> R.string.estado_muy_bueno
    EstadoConservacion.BUENO -> R.string.estado_bueno
    EstadoConservacion.ACEPTABLE -> R.string.estado_aceptable
    EstadoConservacion.PARA_PIEZAS -> R.string.estado_para_piezas
}

// Resume en un texto si trae caja, manual, las dos cosas o ninguna
@StringRes
fun textoCajaManual(anuncio: Anuncio): Int = when {
    anuncio.incluyeCaja && anuncio.incluyeManual -> R.string.caja_y_manual
    anuncio.incluyeCaja -> R.string.solo_caja
    anuncio.incluyeManual -> R.string.solo_manual
    else -> R.string.sin_caja_ni_manual
}