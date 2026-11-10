package com.alejandro.gametrader.ui.pantallas.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.FiltrosCatalogo
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.modelo.Validacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.aplicar_filtros
import com.alejandro.gametrader.recursos.filtro_conservacion
import com.alejandro.gametrader.recursos.filtro_plataforma
import com.alejandro.gametrader.recursos.filtro_precio
import com.alejandro.gametrader.recursos.filtro_tipo
import com.alejandro.gametrader.recursos.filtro_todas
import com.alejandro.gametrader.recursos.filtro_todos
import com.alejandro.gametrader.recursos.filtros
import com.alejandro.gametrader.recursos.limpiar_filtros
import com.alejandro.gametrader.recursos.precio_maximo
import com.alejandro.gametrader.recursos.precio_minimo
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.stringResource

// Hoja inferior con los filtros del catálogo. Los cambios no se aplican hasta pulsar "Ver resultados"
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaFiltros(
    filtros: FiltrosCatalogo,
    plataformas: List<Plataforma>,
    alAplicar: (FiltrosCatalogo) -> Unit,
    alLimpiar: () -> Unit,
    alCerrar: () -> Unit,
) {
    var borrador by remember { mutableStateOf(filtros) }
    var precioMin by remember { mutableStateOf(filtros.precioMin?.let(::importeEditable).orEmpty()) }
    var precioMax by remember { mutableStateOf(filtros.precioMax?.let(::importeEditable).orEmpty()) }
    val errorMin = precioMin.takeIf { it.isNotBlank() }?.let(Validacion::importe)
    val errorMax = precioMax.takeIf { it.isNotBlank() }?.let(Validacion::importe)

    ModalBottomSheet(onDismissRequest = alCerrar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(Res.string.filtros), style = MaterialTheme.typography.headlineMedium)

            GrupoChips(stringResource(Res.string.filtro_plataforma)) {
                Chip(stringResource(Res.string.filtro_todas), borrador.plataformaId == null) {
                    borrador = borrador.copy(plataformaId = null)
                }
                plataformas.forEach { plataforma ->
                    Chip(plataforma.nombre, borrador.plataformaId == plataforma.id) {
                        borrador = borrador.copy(plataformaId = plataforma.id)
                    }
                }
            }
            GrupoChips(stringResource(Res.string.filtro_tipo)) {
                Chip(stringResource(Res.string.filtro_todos), borrador.tipo == null) { borrador = borrador.copy(tipo = null) }
                TipoProducto.entries.forEach { tipo ->
                    Chip(stringResource(tipo.texto()), borrador.tipo == tipo) { borrador = borrador.copy(tipo = tipo) }
                }
            }
            GrupoChips(stringResource(Res.string.filtro_conservacion)) {
                Chip(stringResource(Res.string.filtro_todas), borrador.conservacion == null) {
                    borrador = borrador.copy(conservacion = null)
                }
                EstadoConservacion.entries.forEach { conservacion ->
                    Chip(stringResource(conservacion.texto()), borrador.conservacion == conservacion) {
                        borrador = borrador.copy(conservacion = conservacion)
                    }
                }
            }

            Text(stringResource(Res.string.filtro_precio), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoTexto(
                    valor = precioMin,
                    alCambiar = { precioMin = it },
                    etiqueta = stringResource(Res.string.precio_minimo),
                    error = errorMin,
                    tipoTeclado = KeyboardType.Decimal,
                    sufijo = "€",
                    modifier = Modifier.weight(1f),
                )
                CampoTexto(
                    valor = precioMax,
                    alCambiar = { precioMax = it },
                    etiqueta = stringResource(Res.string.precio_maximo),
                    error = errorMax,
                    tipoTeclado = KeyboardType.Decimal,
                    accionTeclado = ImeAction.Done,
                    sufijo = "€",
                    modifier = Modifier.weight(1f),
                )
            }

            BotonPrincipal(
                texto = stringResource(Res.string.aplicar_filtros),
                habilitado = errorMin == null && errorMax == null,
                alPulsar = {
                    alAplicar(
                        borrador.copy(
                            precioMin = Validacion.leerImporte(precioMin),
                            precioMax = Validacion.leerImporte(precioMax),
                        ),
                    )
                },
            )
            OutlinedButton(onClick = alLimpiar, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.limpiar_filtros))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GrupoChips(titulo: String, chips: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
    }
}

@Composable
private fun Chip(texto: String, seleccionado: Boolean, alPulsar: () -> Unit) {
    FilterChip(selected = seleccionado, onClick = alPulsar, label = { Text(texto) })
}

// Un importe guardado (45.5) tal y como se edita en el campo (45,5)
private fun importeEditable(importe: Double): String =
    if (importe % 1.0 == 0.0) importe.toLong().toString() else importe.toString().replace('.', ',')
