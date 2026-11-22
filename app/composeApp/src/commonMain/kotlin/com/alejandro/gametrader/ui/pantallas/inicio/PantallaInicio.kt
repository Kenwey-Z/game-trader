package com.alejandro.gametrader.ui.pantallas.inicio

import com.alejandro.gametrader.ui.componentes.BotonRelieve
import com.alejandro.gametrader.ui.componentes.TarjetaRelieve
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import com.alejandro.gametrader.ui.componentes.entradaEscalonada
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.alejandro.gametrader.ui.componentes.DeslizarParaRecargar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.app_name
import com.alejandro.gametrader.recursos.borrar_busqueda
import com.alejandro.gametrader.recursos.borrar_todo
import com.alejandro.gametrader.recursos.busquedas_recientes
import com.alejandro.gametrader.recursos.catalogo_vacio_filtros
import com.alejandro.gametrader.recursos.catalogo_vacio_sin_filtros
import com.alejandro.gametrader.recursos.catalogo_vacio_titulo
import com.alejandro.gametrader.recursos.filtros
import com.alejandro.gametrader.recursos.filtros_con_cantidad
import com.alejandro.gametrader.recursos.inicio_buscar
import com.alejandro.gametrader.recursos.limpiar_filtros
import com.alejandro.gametrader.recursos.pestana_anuncios
import com.alejandro.gametrader.recursos.pestana_resenas
import com.alejandro.gametrader.recursos.quitar_busqueda
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.TarjetaAnuncio
import com.alejandro.gametrader.ui.componentes.TarjetaCargando
import com.alejandro.gametrader.ui.componentes.coloresBuscador
import com.alejandro.gametrader.ui.componentes.sombraBuscador
import com.alejandro.gametrader.ui.navegacion.LocalMenuLateral
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import org.jetbrains.compose.resources.stringResource

// Ancho mínimo de cada tarjeta de anuncio: en un móvil en vertical caben dos columnas, y en horizontal o en una
// tablet, todas las que quepan, así que la cuadrícula ocupa siempre toda la pantalla. En el ordenador con el menú
// lateral, bastante más grandes, para que las fotos se vean bien en una pantalla grande
private val ANCHO_MINIMO_TARJETA = 160.dp
private val ANCHO_MINIMO_TARJETA_ORDENADOR = 280.dp

@Composable
fun anchoMinimoTarjeta(): Dp = if (LocalMenuLateral.current) ANCHO_MINIMO_TARJETA_ORDENADOR else ANCHO_MINIMO_TARJETA

enum class PestanaInicio { ANUNCIOS, RESENAS }

// Sección Inicio, con dos pestañas: el catálogo de anuncios y el feed de reseñas
@Composable
fun PantallaInicio(alAbrirAnuncio: (Long) -> Unit, alAbrirPerfil: (Long) -> Unit, alAbrirComentarios: (Long) -> Unit) {
    var pestana by rememberSaveable { mutableStateOf(PestanaInicio.ANUNCIOS) }
    val pestanas: @Composable () -> Unit = { SelectorPestanas(pestana) { pestana = it } }
    when (pestana) {
        PestanaInicio.ANUNCIOS -> CatalogoAnuncios(alAbrirAnuncio, pestanas)
        PestanaInicio.RESENAS -> FeedResenas(alAbrirPerfil, alAbrirComentarios, pestanas)
    }
}

@Composable
private fun SelectorPestanas(actual: PestanaInicio, alElegir: (PestanaInicio) -> Unit) {
    PrimaryTabRow(selectedTabIndex = actual.ordinal, containerColor = MaterialTheme.colorScheme.background) {
        Tab(
            selected = actual == PestanaInicio.ANUNCIOS,
            onClick = { alElegir(PestanaInicio.ANUNCIOS) },
            text = { Text(stringResource(Res.string.pestana_anuncios)) },
        )
        Tab(
            selected = actual == PestanaInicio.RESENAS,
            onClick = { alElegir(PestanaInicio.RESENAS) },
            text = { Text(stringResource(Res.string.pestana_resenas)) },
        )
    }
}

// Pestaña "Anuncios" de Inicio: el catálogo con su buscador, sus filtros y pull-to-refresh.
// Las pestañas de Inicio van en la cabecera, para que se desplacen con la lista
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogoAnuncios(alAbrirAnuncio: (Long) -> Unit, pestanas: @Composable () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { CatalogoViewModel(contenedor.anuncios, contenedor.favoritos, contenedor.preferencias) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val favoritos by viewModel.idsFavoritos.collectAsStateWithLifecycle()
    val recientes by viewModel.busquedasRecientes.collectAsStateWithLifecycle()
    var mostrarFiltros by rememberSaveable { mutableStateOf(false) }
    val estadoLista = rememberLazyGridState()
    // Al volver a Inicio o a la app, los anuncios se ponen al día sin que se note
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.actualizar() }

    val margenSuperior = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    DeslizarParaRecargar(
        recargando = estado.refrescando,
        alRecargar = viewModel::refrescar,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(anchoMinimoTarjeta()),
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
                    recientes = recientes,
                    alBuscar = viewModel::guardarBusqueda,
                    alUsarReciente = viewModel::usarBusqueda,
                    alQuitarReciente = viewModel::quitarBusqueda,
                    alBorrarRecientes = viewModel::borrarBusquedas,
                    alAbrirFiltros = { mostrarFiltros = true },
                )
            }

            when (val anuncios = estado.anuncios) {
                EstadoCarga.Cargando -> items(4) { TarjetaCargando() }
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
                                { BotonRelieve(onClick = viewModel::limpiarFiltros) { Text(stringResource(Res.string.limpiar_filtros)) } }
                            } else {
                                null
                            },
                        )
                    }
                } else {
                    itemsIndexed(anuncios.datos, key = { _, anuncio -> anuncio.id }) { indice, anuncio ->
                        TarjetaAnuncio(
                            titulo = anuncio.titulo,
                            plataforma = anuncio.plataforma,
                            precio = anuncio.precio,
                            conservacion = anuncio.conservacion,
                            region = anuncio.region,
                            incluyeCaja = anuncio.incluyeCaja,
                            incluyeManual = anuncio.incluyeManual,
                            urlFoto = viewModel.urlFoto(anuncio),
                            estado = anuncio.estado,
                            esFavorito = anuncio.id in favoritos,
                            alPulsarFavorito = { viewModel.alternarFavorito(anuncio) },
                            alPulsar = {
                                viewModel.guardarBusqueda()
                                alAbrirAnuncio(anuncio.id)
                            },
                            anuncioId = anuncio.id,
                            // Al cambiar los resultados, las tarjetas se mueven con una animación, y al cargar entran escalonadas
                            modifier = Modifier.animateItem().entradaEscalonada(indice),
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

// Título de la app, pestañas, buscador y botón de filtros (con el número de filtros aplicados). Al tocar el
// buscador vacío se ven las búsquedas recientes
@Composable
private fun Cabecera(
    pestanas: @Composable () -> Unit,
    texto: String,
    cantidadFiltros: Int,
    alCambiarTexto: (String) -> Unit,
    alAbrirFiltros: () -> Unit,
    recientes: List<String>,
    alBuscar: () -> Unit,
    alUsarReciente: (String) -> Unit,
    alQuitarReciente: (String) -> Unit,
    alBorrarRecientes: () -> Unit,
) {
    val foco = LocalFocusManager.current
    var conFoco by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Con el menú lateral (ordenador) el nombre ya está en el menú: no se repite
        if (!LocalMenuLateral.current) {
            Text(
                stringResource(Res.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        pestanas()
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
                keyboardActions = KeyboardActions(onSearch = {
                    alBuscar()
                    foco.clearFocus()
                }),
                shape = MaterialTheme.shapes.extraLarge,
                colors = coloresBuscador(),
                modifier = Modifier.weight(1f).sombraBuscador().onFocusChanged { conFoco = it.isFocused },
            )
            FilledTonalButton(onClick = alAbrirFiltros, modifier = Modifier.padding(start = 4.dp)) {
                Icon(Icons.Outlined.Tune, contentDescription = null)
                Text(
                    if (cantidadFiltros > 0) stringResource(Res.string.filtros_con_cantidad, cantidadFiltros)
                    else stringResource(Res.string.filtros),
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
        if (conFoco && texto.isEmpty() && recientes.isNotEmpty()) {
            BusquedasRecientes(
                recientes = recientes,
                alUsar = { busqueda ->
                    alUsarReciente(busqueda)
                    foco.clearFocus()
                },
                alQuitar = alQuitarReciente,
                alBorrarTodas = alBorrarRecientes,
            )
        }
    }
}

// Lista de búsquedas recientes, debajo del buscador: tocar una la vuelve a hacer, la X la quita
@Composable
private fun BusquedasRecientes(
    recientes: List<String>,
    alUsar: (String) -> Unit,
    alQuitar: (String) -> Unit,
    alBorrarTodas: () -> Unit,
) {
    TarjetaRelieve(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.busquedas_recientes), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = alBorrarTodas) { Text(stringResource(Res.string.borrar_todo)) }
        }
        recientes.forEach { busqueda ->
            Row(
                Modifier.fillMaxWidth().clickable { alUsar(busqueda) }.padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(busqueda, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 12.dp))
                IconButton(onClick = { alQuitar(busqueda) }) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.quitar_busqueda, busqueda))
                }
            }
        }
    }
}
