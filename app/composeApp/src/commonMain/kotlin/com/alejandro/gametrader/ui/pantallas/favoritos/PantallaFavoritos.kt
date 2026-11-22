package com.alejandro.gametrader.ui.pantallas.favoritos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import com.alejandro.gametrader.ui.componentes.entradaEscalonada
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.favoritos_vacio_texto
import com.alejandro.gametrader.recursos.favoritos_vacio_titulo
import com.alejandro.gametrader.recursos.nav_favoritos
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.TarjetaAnuncio
import com.alejandro.gametrader.ui.componentes.ZonaRecargable
import com.alejandro.gametrader.ui.componentes.texto
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import com.alejandro.gametrader.ui.pantallas.inicio.anchoMinimoTarjeta
import com.alejandro.gametrader.ui.pantallas.inicio.filaCompleta
import org.jetbrains.compose.resources.stringResource

// Sección Favoritos: los anuncios guardados en mi cuenta, los mismos en el móvil y en el ordenador. Si un anuncio ha
// cambiado de precio desde que lo guardé, la tarjeta lo dice. El corazón lo quita de la lista
@Composable
fun PantallaFavoritos(alAbrirAnuncio: (Long) -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { FavoritosViewModel(contenedor.favoritos, contenedor.anuncios) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Cada vez que se abre la sección se piden a la API, para ver los precios y estados de ahora
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }

    val favoritos = when (val carga = estado.favoritos) {
        EstadoCarga.Cargando -> return EstadoCargando()
        is EstadoCarga.Error -> return EstadoError(carga.mensaje, viewModel::reintentar)
        is EstadoCarga.Contenido -> carga.datos
    }
    val margenSuperior = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    ZonaRecargable(alRecargar = viewModel::recargar) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(anchoMinimoTarjeta()),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = margenSuperior + 16.dp, bottom = espacioInferiorMenu()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        filaCompleta {
            Text(
                stringResource(Res.string.nav_favoritos),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        estado.errorAccion?.let { error -> filaCompleta { Aviso(error.texto(), esError = true) } }
        if (favoritos.isEmpty()) {
            filaCompleta {
                EstadoVacio(
                    icono = Icons.Outlined.FavoriteBorder,
                    titulo = stringResource(Res.string.favoritos_vacio_titulo),
                    texto = stringResource(Res.string.favoritos_vacio_texto),
                )
            }
        }
        itemsIndexed(favoritos, key = { _, favorito -> favorito.anuncio.id }) { indice, favorito ->
            val anuncio = favorito.anuncio
            TarjetaAnuncio(
                titulo = anuncio.titulo,
                plataforma = anuncio.plataforma,
                precio = anuncio.precio,
                conservacion = anuncio.conservacion,
                region = anuncio.region,
                incluyeCaja = anuncio.incluyeCaja,
                incluyeManual = anuncio.incluyeManual,
                urlFoto = viewModel.urlFoto(favorito),
                esFavorito = true,
                alPulsarFavorito = { viewModel.quitar(anuncio.id) },
                alPulsar = { alAbrirAnuncio(anuncio.id) },
                estado = anuncio.estado,
                // La tarjeta enseña "Bajó de..." o "Subió de..." si el precio no es el de cuando se guardó
                precioAnterior = favorito.precioGuardado,
                anuncioId = anuncio.id,
                // Al quitar un favorito, los demás se recolocan con una animación
                modifier = Modifier.animateItem().entradaEscalonada(indice),
            )
        }
    }
    }
}
