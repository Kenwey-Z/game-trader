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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.PerfilPublico
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.app_name
import com.alejandro.gametrader.recursos.bibliotecas_vacio
import com.alejandro.gametrader.recursos.buscar_bibliotecas
import com.alejandro.gametrader.recursos.objetos_biblioteca
import org.jetbrains.compose.resources.pluralStringResource
import com.alejandro.gametrader.recursos.pestana_anuncios
import com.alejandro.gametrader.recursos.pestana_bibliotecas
import com.alejandro.gametrader.recursos.pestana_resenas
import com.alejandro.gametrader.ui.componentes.ELEVACION_TARJETA
import com.alejandro.gametrader.ui.componentes.coloresBuscador
import com.alejandro.gametrader.ui.componentes.sombraBuscador
import com.alejandro.gametrader.ui.componentes.Desplegable
import com.alejandro.gametrader.ui.componentes.OpcionDesplegable
import com.alejandro.gametrader.ui.componentes.opcionesPlataformas
import com.alejandro.gametrader.recursos.filtro_plataforma
import com.alejandro.gametrader.recursos.filtro_todas
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.ResumenValoracion
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import com.alejandro.gametrader.ui.pantallas.perfil.Inicial
import org.jetbrains.compose.resources.stringResource

enum class PestanaInicio { ANUNCIOS, BIBLIOTECAS, RESENAS }

// Sección Inicio, con tres pestañas: el catálogo de anuncios, "Descubrir bibliotecas" y el feed de reseñas
@Composable
fun PantallaInicio(alAbrirAnuncio: (Long) -> Unit, alAbrirPerfil: (Long) -> Unit) {
    var pestana by rememberSaveable { mutableStateOf(PestanaInicio.ANUNCIOS) }
    val pestanas: @Composable () -> Unit = { SelectorPestanas(pestana) { pestana = it } }
    when (pestana) {
        PestanaInicio.ANUNCIOS -> CatalogoAnuncios(alAbrirAnuncio, pestanas)
        PestanaInicio.BIBLIOTECAS -> DescubrirBibliotecas(alAbrirPerfil, pestanas)
        PestanaInicio.RESENAS -> FeedResenas(alAbrirPerfil, pestanas)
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
            selected = actual == PestanaInicio.BIBLIOTECAS,
            onClick = { alElegir(PestanaInicio.BIBLIOTECAS) },
            text = { Text(stringResource(Res.string.pestana_bibliotecas)) },
        )
        Tab(
            selected = actual == PestanaInicio.RESENAS,
            onClick = { alElegir(PestanaInicio.RESENAS) },
            text = { Text(stringResource(Res.string.pestana_resenas)) },
        )
    }
}

// Pestaña "Bibliotecas": las mejor valoradas primero, con buscador por juego y filtro de plataforma
@Composable
private fun DescubrirBibliotecas(alAbrirPerfil: (Long) -> Unit, pestanas: @Composable () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { BibliotecasViewModel(contenedor.bibliotecas, contenedor.anuncios) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val margenSuperior = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    LazyVerticalGrid(
        columns = GridCells.Adaptive(ANCHO_MINIMO_TARJETA_BIBLIOTECA),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = margenSuperior + 16.dp, bottom = espacioInferiorMenu()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        filaCompleta {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.app_name), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                pestanas()
                OutlinedTextField(
                    value = estado.texto,
                    onValueChange = viewModel::cambiarTexto,
                    placeholder = { Text(stringResource(Res.string.buscar_bibliotecas), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = coloresBuscador(),
                    modifier = Modifier.fillMaxWidth().sombraBuscador(),
                )
                Desplegable(
                    etiqueta = stringResource(Res.string.filtro_plataforma),
                    opciones = listOf(OpcionDesplegable<Long?>(null, stringResource(Res.string.filtro_todas))) + opcionesPlataformas(estado.plataformas),
                    seleccionado = estado.plataformaId,
                    alElegir = viewModel::elegirPlataforma,
                )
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
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(ELEVACION_TARJETA),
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
                    listOfNotNull(perfil.ciudad, pluralStringResource(Res.plurals.objetos_biblioteca, perfil.objetosBiblioteca.toInt(), perfil.objetosBiblioteca.toInt())).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ResumenValoracion(perfil.valoracionMedia, perfil.numeroValoraciones)
            }
        }
    }
}
