package com.alejandro.gametrader.ui.pantallas.biblioteca

import com.alejandro.gametrader.ui.componentes.BotonRedondoRelieve
import com.alejandro.gametrader.ui.componentes.BotonFlotanteRelieve
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.accion_editar
import com.alejandro.gametrader.recursos.accion_marcar_favorito
import com.alejandro.gametrader.recursos.accion_quitar_favorito
import com.alejandro.gametrader.recursos.coleccion
import com.alejandro.gametrader.recursos.accion_poner_venta
import com.alejandro.gametrader.recursos.accion_quitar
import com.alejandro.gametrader.recursos.boton_anadir_objeto
import com.alejandro.gametrader.recursos.mas_opciones
import com.alejandro.gametrader.recursos.mi_biblioteca
import com.alejandro.gametrader.recursos.mi_biblioteca_explicacion
import com.alejandro.gametrader.recursos.mi_biblioteca_vacia
import com.alejandro.gametrader.recursos.quitar_objeto_explicacion
import com.alejandro.gametrader.recursos.quitar_objeto_pregunta
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.DialogoConfirmacion
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.FilaFavoritos
import com.alejandro.gametrader.ui.componentes.TarjetaElemento
import com.alejandro.gametrader.ui.componentes.texto
import com.alejandro.gametrader.ui.pantallas.inicio.filaCompleta
import org.jetbrains.compose.resources.stringResource

// Ancho mínimo de cada objeto en la cuadrícula: dos columnas en un móvil, más en tablet
val ANCHO_MINIMO_OBJETO = 160.dp

// Mi biblioteca: arriba mis juegos favoritos y debajo la cuadrícula con toda mi colección. Desde cada
// objeto se puede editar, marcar como favorito, ponerlo a la venta (abre Vender con sus datos) o quitarlo
@Composable
fun PantallaMiBiblioteca(
    alVolver: () -> Unit,
    alAnadir: () -> Unit,
    alEditar: (Long) -> Unit,
    alPonerALaVenta: (Long) -> Unit,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { MiBibliotecaViewModel(contenedor.bibliotecas) }
    val elementos by viewModel.elementos.collectAsStateWithLifecycle()
    val errorAccion by viewModel.errorAccion.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }

    Scaffold(
        topBar = { BarraSecundaria(stringResource(Res.string.mi_biblioteca), alVolver) },
        floatingActionButton = {
            // La descripción se pone a mano: el texto de este botón no siempre llega a los lectores de pantalla
            val textoAnadir = stringResource(Res.string.boton_anadir_objeto)
            BotonFlotanteRelieve(
                onClick = alAnadir,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(textoAnadir) },
                modifier = Modifier.navigationBarsPadding().semantics { contentDescription = textoAnadir },
            )
        },
    ) { margenes ->
        Box(Modifier.fillMaxSize().padding(margenes)) {
            when (val carga = elementos) {
                EstadoCarga.Cargando -> EstadoCargando()
                is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::cargar)
                is EstadoCarga.Contenido -> if (carga.datos.isEmpty()) {
                    EstadoVacio(
                        icono = Icons.Outlined.CollectionsBookmark,
                        titulo = stringResource(Res.string.mi_biblioteca),
                        texto = stringResource(Res.string.mi_biblioteca_vacia),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(ANCHO_MINIMO_OBJETO),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        filaCompleta {
                            Text(
                                stringResource(Res.string.mi_biblioteca_explicacion),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        errorAccion?.let { mensaje -> filaCompleta { Aviso(mensaje.texto(), esError = true) } }
                        filaCompleta {
                            FilaFavoritos(
                                favoritos = carga.datos.filter { it.destacado },
                                urlFoto = viewModel::urlFoto,
                                mostrarHuecos = true,
                                alPulsar = { alEditar(it.id) },
                            )
                        }
                        filaCompleta { Text(stringResource(Res.string.coleccion), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
                        items(carga.datos, key = { it.id }) { elemento ->
                            TarjetaElemento(
                                elemento = elemento,
                                urlFoto = viewModel.urlFoto(elemento),
                                alPulsar = { alEditar(elemento.id) },
                                menu = {
                                    MenuElemento(
                                        esFavorito = elemento.destacado,
                                        alEditar = { alEditar(elemento.id) },
                                        alAlternarFavorito = { viewModel.alternarFavorito(elemento) },
                                        alPonerALaVenta = { alPonerALaVenta(elemento.id) },
                                        alQuitar = { viewModel.quitar(elemento) },
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

// Menú "⋮" de un objeto de mi biblioteca. Quitar pide confirmación; marcar como favorito lo destaca arriba
@Composable
private fun MenuElemento(
    esFavorito: Boolean,
    alEditar: () -> Unit,
    alAlternarFavorito: () -> Unit,
    alPonerALaVenta: () -> Unit,
    alQuitar: () -> Unit,
) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    var confirmar by rememberSaveable { mutableStateOf(false) }
    Box {
        BotonRedondoRelieve(onClick = { abierto = true }) {
            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(Res.string.mas_opciones))
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, shape = MaterialTheme.shapes.large, containerColor = MaterialTheme.colorScheme.background) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.accion_editar)) },
                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                onClick = { abierto = false; alEditar() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(if (esFavorito) Res.string.accion_quitar_favorito else Res.string.accion_marcar_favorito)) },
                leadingIcon = { Icon(if (esFavorito) Icons.Outlined.StarOutline else Icons.Filled.Star, contentDescription = null) },
                onClick = { abierto = false; alAlternarFavorito() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.accion_poner_venta)) },
                leadingIcon = { Icon(Icons.Outlined.Sell, contentDescription = null) },
                onClick = { abierto = false; alPonerALaVenta() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.accion_quitar)) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                onClick = { abierto = false; confirmar = true },
            )
        }
    }
    if (confirmar) {
        DialogoConfirmacion(
            titulo = stringResource(Res.string.quitar_objeto_pregunta),
            texto = stringResource(Res.string.quitar_objeto_explicacion),
            textoConfirmar = stringResource(Res.string.accion_quitar),
            alConfirmar = { confirmar = false; alQuitar() },
            alCancelar = { confirmar = false },
        )
    }
}
