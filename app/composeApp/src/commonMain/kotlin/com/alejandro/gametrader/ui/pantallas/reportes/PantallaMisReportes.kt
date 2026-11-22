package com.alejandro.gametrader.ui.pantallas.reportes

import com.alejandro.gametrader.ui.componentes.SeparadorRelieve
import com.alejandro.gametrader.ui.componentes.BotonRelieve
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.Reporte
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.aviso_respuesta_soporte
import com.alejandro.gametrader.recursos.mis_reportes
import com.alejandro.gametrader.recursos.mis_reportes_vacio
import com.alejandro.gametrader.recursos.mis_reportes_vacio_texto
import com.alejandro.gametrader.recursos.reportar_app
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.formatearFecha
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.stringResource

// Mis reportes, el más reciente arriba, con su estado. Desde aquí también se puede informar de un problema de la app
@Composable
fun PantallaMisReportes(alVolver: () -> Unit, alReportarApp: () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { MisReportesViewModel(contenedor.reportes) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }

    Scaffold(topBar = { BarraSecundaria(stringResource(Res.string.mis_reportes), alVolver) }) { margenes ->
        when (val carga = estado) {
            EstadoCarga.Cargando -> EstadoCargando(Modifier.padding(margenes))
            is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::cargar, Modifier.padding(margenes))
            is EstadoCarga.Contenido -> if (carga.datos.isEmpty()) {
                EstadoVacio(
                    icono = Icons.Outlined.Flag,
                    titulo = stringResource(Res.string.mis_reportes_vacio),
                    texto = stringResource(Res.string.mis_reportes_vacio_texto),
                    modifier = Modifier.padding(margenes),
                    accion = { BotonRelieve(onClick = alReportarApp) { Text(stringResource(Res.string.reportar_app)) } },
                )
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(margenes), contentPadding = PaddingValues(vertical = 8.dp)) {
                    item {
                        BotonRelieve(onClick = alReportarApp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                            Text(stringResource(Res.string.reportar_app))
                        }
                    }
                    items(carga.datos, key = { it.id }) { reporte ->
                        FilaReporte(reporte)
                        SeparadorRelieve()
                    }
                }
            }
        }
    }
}

// Un reporte: asunto y estado, de qué trata (tipo, motivo y el anuncio o el usuario), la respuesta del soporte y la fecha
@Composable
private fun FilaReporte(reporte: Reporte) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                reporte.asunto,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            AssistChip(onClick = {}, label = { Text(stringResource(reporte.estado.texto())) })
        }
        val detalle = listOfNotNull(stringResource(reporte.tipo.texto()), stringResource(reporte.categoria.texto()), reporte.sobre)
        Text(detalle.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
        reporte.respuesta?.let {
            Text(stringResource(Res.string.aviso_respuesta_soporte, it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Text(formatearFecha(reporte.fecha), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
