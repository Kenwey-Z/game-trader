package com.alejandro.gametrader.ui.pantallas.inicio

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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as itemsFila
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Headset
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.VideogameAsset
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.StringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.PerfilPublico
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.app_name
import com.alejandro.gametrader.recursos.bibliotecas_vacio
import com.alejandro.gametrader.recursos.buscar_bibliotecas
import com.alejandro.gametrader.recursos.objetos_biblioteca
import com.alejandro.gametrader.recursos.categoria_accesorios
import com.alejandro.gametrader.recursos.categoria_bibliotecas
import com.alejandro.gametrader.recursos.categoria_consolas
import com.alejandro.gametrader.recursos.categoria_juegos
import com.alejandro.gametrader.recursos.categoria_todo
import com.alejandro.gametrader.recursos.pestana_bibliotecas
import com.alejandro.gametrader.ui.componentes.Chip
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.ResumenValoracion
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import com.alejandro.gametrader.ui.pantallas.perfil.Inicial
import org.jetbrains.compose.resources.stringResource

enum class PestanaInicio { ANUNCIOS, BIBLIOTECAS }

// Sección Inicio: el catálogo de anuncios y "Descubrir bibliotecas", que se eligen en la fila de categorías
@Composable
fun PantallaInicio(alAbrirAnuncio: (Long) -> Unit, alAbrirPerfil: (Long) -> Unit) {
    var pestana by rememberSaveable { mutableStateOf(PestanaInicio.ANUNCIOS) }
    // Es el mismo ViewModel que usa el catálogo: los dos lo piden desde la misma pantalla
    val contenedor = LocalContenedor.current
    val catalogo = viewModel { CatalogoViewModel(contenedor.anuncios, contenedor.favoritos, contenedor.preferencias) }
    val estadoCatalogo by catalogo.estado.collectAsStateWithLifecycle()
    val pestanas: @Composable () -> Unit = {
        FilaCategorias(
            tipo = estadoCatalogo.filtros.tipo,
            enBibliotecas = pestana == PestanaInicio.BIBLIOTECAS,
            alElegirTipo = { tipo ->
                pestana = PestanaInicio.ANUNCIOS
                catalogo.elegirTipo(tipo)
            },
            alElegirBibliotecas = { pestana = PestanaInicio.BIBLIOTECAS },
        )
    }
    when (pestana) {
        PestanaInicio.ANUNCIOS -> CatalogoAnuncios(alAbrirAnuncio, pestanas)
        PestanaInicio.BIBLIOTECAS -> DescubrirBibliotecas(alAbrirPerfil, pestanas)
    }
}

// Fila de categorías con icono, debajo del buscador. "Bibliotecas" lleva a Descubrir bibliotecas
@Composable
private fun FilaCategorias(
    tipo: TipoProducto?,
    enBibliotecas: Boolean,
    alElegirTipo: (TipoProducto?) -> Unit,
    alElegirBibliotecas: () -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Categoria(Icons.Outlined.Apps, Res.string.categoria_todo, !enBibliotecas && tipo == null) { alElegirTipo(null) } }
        item { Categoria(Icons.Outlined.VideogameAsset, Res.string.categoria_consolas, !enBibliotecas && tipo == TipoProducto.CONSOLA) { alElegirTipo(TipoProducto.CONSOLA) } }
        item { Categoria(Icons.Outlined.SportsEsports, Res.string.categoria_juegos, !enBibliotecas && tipo == TipoProducto.JUEGO) { alElegirTipo(TipoProducto.JUEGO) } }
        item { Categoria(Icons.Outlined.Headset, Res.string.categoria_accesorios, !enBibliotecas && tipo == TipoProducto.ACCESORIO) { alElegirTipo(TipoProducto.ACCESORIO) } }
        item { Categoria(Icons.Outlined.CollectionsBookmark, Res.string.categoria_bibliotecas, enBibliotecas, alElegirBibliotecas) }
    }
}

@Composable
private fun Categoria(icono: ImageVector, texto: StringResource, elegida: Boolean, alPulsar: () -> Unit) {
    FilterChip(
        selected = elegida,
        onClick = alPulsar,
        label = { Text(stringResource(texto)) },
        leadingIcon = { Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp)) },
        shape = CircleShape,
    )
}

// Pestaña "Bibliotecas": las mejor valoradas primero, con buscador por juego y filtro de plataforma
@Composable
private fun DescubrirBibliotecas(alAbrirPerfil: (Long) -> Unit, pestanas: @Composable () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { BibliotecasViewModel(contenedor.bibliotecas, contenedor.anuncios) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val margenSuperior = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    LazyVerticalGrid(
        columns = GridCells.Adaptive(ANCHO_MINIMO_TARJETA),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = margenSuperior + 16.dp, bottom = espacioInferiorMenu()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        filaCompleta {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.app_name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = estado.texto,
                    onValueChange = viewModel::cambiarTexto,
                    placeholder = { Text(stringResource(Res.string.buscar_bibliotecas), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth(),
                )
                pestanas()
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsFila(estado.plataformas, key = { it.id }) { plataforma ->
                        Chip(plataforma.nombre, estado.plataformaId == plataforma.id) { viewModel.elegirPlataforma(plataforma.id) }
                    }
                }
            }
        }
        when (val resultados = estado.resultados) {
            EstadoCarga.Cargando -> filaCompleta { EstadoCargando(Modifier.padding(top = 48.dp)) }
            is EstadoCarga.Error -> filaCompleta { EstadoError(resultados.mensaje, viewModel::cargar, Modifier.padding(top = 32.dp)) }
            is EstadoCarga.Contenido -> if (resultados.datos.isEmpty()) {
                filaCompleta {
                    EstadoVacio(
                        icono = Icons.Outlined.CollectionsBookmark,
                        titulo = stringResource(Res.string.pestana_bibliotecas),
                        texto = stringResource(Res.string.bibliotecas_vacio),
                        modifier = Modifier.padding(top = 32.dp),
                    )
                }
            } else {
                items(resultados.datos, key = { it.id }) { perfil -> TarjetaBiblioteca(perfil) { alAbrirPerfil(perfil.id) } }
            }
        }
    }
}

// Una biblioteca en "Descubrir": el dueño, su ciudad, su valoración media y cuántos objetos tiene
@Composable
private fun TarjetaBiblioteca(perfil: PerfilPublico, alPulsar: () -> Unit) {
    Card(
        onClick = alPulsar,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Inicial(perfil.nombre)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(perfil.nombre, style = MaterialTheme.typography.titleLarge)
                Text(
                    listOfNotNull(perfil.ciudad, stringResource(Res.string.objetos_biblioteca, perfil.objetosBiblioteca.toInt())).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ResumenValoracion(perfil.valoracionMedia, perfil.numeroValoraciones)
            }
        }
    }
}
