package com.alejandro.gametrader.ui.pantallas.inicio

import com.alejandro.gametrader.ui.componentes.BotonRelieve
import com.alejandro.gametrader.recursos.filtro_region
import com.alejandro.gametrader.recursos.filtro_completitud
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.modelo.Completitud
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.alejandro.gametrader.recursos.filtro_modelo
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
import com.alejandro.gametrader.ui.componentes.Desplegable
import com.alejandro.gametrader.ui.componentes.OpcionDesplegable
import com.alejandro.gametrader.ui.componentes.opcionesPlataformas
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

    ModalBottomSheet(
        onDismissRequest = alCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(Res.string.filtros), style = MaterialTheme.typography.headlineMedium)

            val todas = stringResource(Res.string.filtro_todas)
            val todos = stringResource(Res.string.filtro_todos)
            Desplegable(
                etiqueta = stringResource(Res.string.filtro_plataforma),
                opciones = listOf(OpcionDesplegable<Long?>(null, todas)) + opcionesPlataformas(plataformas),
                seleccionado = borrador.plataformaId,
                alElegir = { borrador = borrador.copy(plataformaId = it, modeloId = null) },
            )
            // El modelo (Fat, Slim...) solo se ofrece si la plataforma elegida tiene modelos
            val modelos = plataformas.firstOrNull { it.id == borrador.plataformaId }?.modelos.orEmpty()
            if (modelos.isNotEmpty()) {
                Desplegable(
                    etiqueta = stringResource(Res.string.filtro_modelo),
                    opciones = listOf(OpcionDesplegable<Long?>(null, todos)) + modelos.map { OpcionDesplegable<Long?>(it.id, it.nombre) },
                    seleccionado = borrador.modeloId,
                    alElegir = { borrador = borrador.copy(modeloId = it) },
                )
            }
            Desplegable(
                etiqueta = stringResource(Res.string.filtro_tipo),
                opciones = listOf(OpcionDesplegable<TipoProducto?>(null, todos)) +
                    TipoProducto.entries.map { OpcionDesplegable<TipoProducto?>(it, stringResource(it.texto())) },
                seleccionado = borrador.tipo,
                alElegir = { borrador = borrador.copy(tipo = it) },
            )
            Desplegable(
                etiqueta = stringResource(Res.string.filtro_conservacion),
                opciones = listOf(OpcionDesplegable<EstadoConservacion?>(null, todas)) +
                    EstadoConservacion.entries.map { OpcionDesplegable<EstadoConservacion?>(it, stringResource(it.texto())) },
                seleccionado = borrador.conservacion,
                alElegir = { borrador = borrador.copy(conservacion = it) },
            )
            Desplegable(
                etiqueta = stringResource(Res.string.filtro_completitud),
                opciones = listOf(OpcionDesplegable<Completitud?>(null, todas)) +
                    Completitud.entries.map { OpcionDesplegable<Completitud?>(it, stringResource(it.texto())) },
                seleccionado = borrador.completitud,
                alElegir = { borrador = borrador.copy(completitud = it) },
            )
            Desplegable(
                etiqueta = stringResource(Res.string.filtro_region),
                opciones = listOf(OpcionDesplegable<RegionJuego?>(null, todas)) +
                    RegionJuego.entries.map { OpcionDesplegable<RegionJuego?>(it, stringResource(it.texto())) },
                seleccionado = borrador.region,
                alElegir = { borrador = borrador.copy(region = it) },
            )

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
            BotonRelieve(onClick = alLimpiar, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.limpiar_filtros))
            }
        }
    }
}

// Un importe guardado (45.5) tal y como se edita en el campo (45,5)
private fun importeEditable(importe: Double): String =
    if (importe % 1.0 == 0.0) importe.toLong().toString() else importe.toString().replace('.', ',')
