package com.alejandro.gametrader.ui.pantallas.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.app_name
import com.alejandro.gametrader.recursos.borrar_busqueda
import com.alejandro.gametrader.recursos.catalogo_vacio_filtros
import com.alejandro.gametrader.recursos.catalogo_vacio_sin_filtros
import com.alejandro.gametrader.recursos.catalogo_vacio_titulo
import com.alejandro.gametrader.recursos.filtros
import com.alejandro.gametrader.recursos.filtros_con_cantidad
import com.alejandro.gametrader.recursos.inicio_buscar
import com.alejandro.gametrader.recursos.limpiar_filtros
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.TarjetaCompacta
import com.alejandro.gametrader.ui.componentes.TarjetaCargando
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import org.jetbrains.compose.resources.stringResource

// Ancho mínimo de cada tarjeta: en un móvil en vertical cabe una columna; en horizontal o en tablet, varias
val ANCHO_MINIMO_TARJETA = 280.dp

// Ancho mínimo de las tarjetas compactas de Inicio: dos columnas en un móvil, cuatro o más en tablet
val ANCHO_MINIMO_COMPACTA = 160.dp

// Pestaña "Anuncios" de Inicio: el catálogo con su buscador, sus filtros y pull-to-refresh.
// Las pestañas de Inicio van en la cabecera, para que se desplacen con la lista
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogoAnuncios(alAbrirAnuncio: (Long) -> Unit, pestanas: @Composable () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { CatalogoViewModel(contenedor.anuncios, contenedor.favoritos, contenedor.preferencias) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val favoritos by viewModel.idsFavoritos.collectAsStateWithLifecycle()
    var mostrarFiltros by rememberSaveable { mutableStateOf(false) }
    val estadoLista = rememberLazyGridState()

    val margenSuperior = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    PullToRefreshBox(
        isRefreshing = estado.refrescando,
        onRefresh = viewModel::refrescar,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(ANCHO_MINIMO_COMPACTA),
            state = estadoLista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = margenSuperior + 16.dp,
                bottom = espacioInferiorMenu(),
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            filaCompleta {
                Cabecera(
                    pestanas = pestanas,
                    texto = estado.filtros.texto,
                    cantidadFiltros = estado.filtros.cantidad,
                    alCambiarTexto = viewModel::cambiarTexto,
                    alAbrirFiltros = { mostrarFiltros = true },
                )
            }

            when (val anuncios = estado.anuncios) {
                EstadoCarga.Cargando -> items(6) { TarjetaCargando() }
                is EstadoCarga.Error -> filaCompleta {
                    EstadoError(anuncios.mensaje, viewModel::reintentar, Modifier.padding(top = 32.dp))
                }
                is EstadoCarga.Contenido -> if (anuncios.datos.isEmpty()) {
                    filaCompleta {
                        val hayFiltros = !estado.filtros.vacios
                        EstadoVacio(
                            icono = Icons.Outlined.SearchOff,
                            titulo = stringResource(Res.string.catalogo_vacio_titulo),
                            texto = stringResource(
                                if (hayFiltros) Res.string.catalogo_vacio_filtros else Res.string.catalogo_vacio_sin_filtros,
                            ),
                            modifier = Modifier.padding(top = 32.dp),
                            accion = if (hayFiltros) {
                                { OutlinedButton(onClick = viewModel::limpiarFiltros) { Text(stringResource(Res.string.limpiar_filtros)) } }
                            } else {
                                null
                            },
                        )
                    }
                } else {
                    items(anuncios.datos, key = { it.id }) { anuncio ->
                        TarjetaCompacta(
                            titulo = anuncio.titulo,
                            precio = anuncio.precio,
                            detalle = listOfNotNull(anuncio.plataforma, anuncio.vendedor.ciudad).joinToString(" · "),
                            urlFoto = viewModel.urlFoto(anuncio),
                            estado = anuncio.estado,
                            esFavorito = anuncio.id in favoritos,
                            alPulsarFavorito = { viewModel.alternarFavorito(anuncio) },
                            alPulsar = { alAbrirAnuncio(anuncio.id) },
                        )
                    }
                }
            }
        }
    }

    if (mostrarFiltros) {
        HojaFiltros(
            filtros = estado.filtros,
            plataformas = estado.plataformas,
            alAplicar = {
                viewModel.aplicarFiltros(it)
                mostrarFiltros = false
            },
            alLimpiar = {
                viewModel.limpiarFiltros()
                mostrarFiltros = false
            },
            alCerrar = { mostrarFiltros = false },
        )
    }
}

// Elemento de la cuadrícula que ocupa todo el ancho (cabecera, estados vacío y de error)
fun LazyGridScope.filaCompleta(contenido: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { contenido() }
}

// Cabecera al estilo de las apps de segunda mano: el nombre de la app, el buscador con el botón de filtros
// (con el número de filtros aplicados) y debajo la fila de categorías
@Composable
private fun Cabecera(
    pestanas: @Composable () -> Unit,
    texto: String,
    cantidadFiltros: Int,
    alCambiarTexto: (String) -> Unit,
    alAbrirFiltros: () -> Unit,
) {
    val foco = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(Res.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = texto,
                onValueChange = alCambiarTexto,
                placeholder = { Text(stringResource(Res.string.inicio_buscar), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = if (texto.isNotEmpty()) {
                    {
                        IconButton(onClick = { alCambiarTexto("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.borrar_busqueda))
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { foco.clearFocus() }),
                shape = MaterialTheme.shapes.extraLarge,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                modifier = Modifier.weight(1f),
            )
            // Botón de filtros con un círculo que dice cuántos hay aplicados
            BadgedBox(badge = { if (cantidadFiltros > 0) Badge { Text("$cantidadFiltros") } }) {
                FilledTonalIconButton(onClick = alAbrirFiltros, modifier = Modifier.size(52.dp)) {
                    Icon(
                        Icons.Outlined.Tune,
                        contentDescription = if (cantidadFiltros > 0) stringResource(Res.string.filtros_con_cantidad, cantidadFiltros)
                        else stringResource(Res.string.filtros),
                    )
                }
            }
        }
        pestanas()
    }
}
