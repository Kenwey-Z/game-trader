package com.alejandro.gametrader.ui.pantallas.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import com.alejandro.gametrader.ui.componentes.DeslizarParaRecargar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.app_name
import com.alejandro.gametrader.recursos.boton_resenar
import com.alejandro.gametrader.recursos.feed_amigos
import com.alejandro.gametrader.recursos.feed_todos
import com.alejandro.gametrader.recursos.feed_vacio
import com.alejandro.gametrader.recursos.feed_vacio_amigos
import com.alejandro.gametrader.recursos.pestana_resenas
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.TarjetaResena
import com.alejandro.gametrader.ui.navegacion.LocalMenuLateral
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import com.alejandro.gametrader.ui.pantallas.resenas.ANCHO_MINIMO_RESENA
import com.alejandro.gametrader.ui.pantallas.resenas.DialogoResena
import com.alejandro.gametrader.ui.pantallas.resenas.FeedResenasViewModel
import com.alejandro.gametrader.ui.pantallas.resenas.ResenasViewModel
import org.jetbrains.compose.resources.stringResource

// Pestaña "Reseñas" de Inicio: el feed con las últimas reseñas de todos o solo de mis amigos. Pulsar el
// nombre del autor abre su perfil; el corazón da "me gusta" y el bocadillo abre los comentarios.
// Con el botón "Reseñar" escribo una reseña sin salir del feed
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedResenas(alAbrirPerfil: (Long) -> Unit, alAbrirComentarios: (Long) -> Unit, pestanas: @Composable () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { FeedResenasViewModel(contenedor.resenas) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }

    // Mis reseñas, para escribir una nueva desde aquí con el mismo formulario que en "Mis reseñas". Cuando se
    // guarda, el feed se recarga para que salga arriba
    val miId = (contenedor.sesion.estado.collectAsStateWithLifecycle().value as? EstadoSesion.Iniciada)?.usuario?.id ?: return
    val misResenas = viewModel(key = "resenas-$miId") { ResenasViewModel(miId, contenedor.resenas, contenedor.anuncios, contenedor.sesion, contenedor.catalogo) }
    val estadoMias by misResenas.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estadoMias.resenas) { if (estadoMias.resenas is EstadoCarga.Contenido) viewModel.cargar() }
    val margenSuperior = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    DeslizarParaRecargar(recargando = estado.refrescando, alRecargar = viewModel::refrescar, modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(ANCHO_MINIMO_RESENA),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = margenSuperior + 16.dp, bottom = espacioInferiorMenu()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            filaCompleta {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Con el menú lateral (ordenador) el nombre ya está en el menú: no se repite
                    if (!LocalMenuLateral.current) {
                        Text(stringResource(Res.string.app_name), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    pestanas()
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf(false to Res.string.feed_todos, true to Res.string.feed_amigos).forEachIndexed { indice, (soloAmigos, texto) ->
                            SegmentedButton(
                                selected = estado.soloAmigos == soloAmigos,
                                onClick = { viewModel.elegirSoloAmigos(soloAmigos) },
                                shape = SegmentedButtonDefaults.itemShape(indice, 2),
                                label = { Text(stringResource(texto)) },
                            )
                        }
                    }
                }
            }
            when (val carga = estado.resenas) {
                EstadoCarga.Cargando -> filaCompleta { EstadoCargando(Modifier.padding(top = 48.dp)) }
                is EstadoCarga.Error -> filaCompleta { EstadoError(carga.mensaje, viewModel::cargar, Modifier.padding(top = 32.dp)) }
                is EstadoCarga.Contenido -> if (carga.datos.isEmpty()) {
                    filaCompleta {
                        EstadoVacio(
                            icono = Icons.Outlined.RateReview,
                            titulo = stringResource(Res.string.pestana_resenas),
                            texto = stringResource(if (estado.soloAmigos) Res.string.feed_vacio_amigos else Res.string.feed_vacio),
                            modifier = Modifier.padding(top = 32.dp),
                        )
                    }
                } else {
                    items(carga.datos, key = { it.id }) { resena ->
                        TarjetaResena(
                            resena = resena,
                            alPulsarAutor = { alAbrirPerfil(resena.autor.id) },
                            alPulsarMeGusta = { viewModel.alternarMeGusta(resena) },
                            alAbrirComentarios = { alAbrirComentarios(resena.id) },
                        )
                    }
                }
            }
        }

        // Encima del menú flotante, abajo a la derecha
        val textoResenar = stringResource(Res.string.boton_resenar)
        ExtendedFloatingActionButton(
            onClick = misResenas::nuevaResena,
            icon = { Icon(Icons.Outlined.RateReview, contentDescription = null) },
            text = { Text(textoResenar) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = espacioInferiorMenu())
                .semantics { contentDescription = textoResenar },
        )
    }

    estadoMias.formulario?.let { formulario ->
        DialogoResena(formulario = formulario, plataformas = estadoMias.plataformas, viewModel = misResenas)
    }
}
