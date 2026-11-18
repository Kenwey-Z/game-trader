package com.alejandro.gametrader.ui.pantallas.favoritos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.favoritos_vacio_texto
import com.alejandro.gametrader.recursos.favoritos_vacio_titulo
import com.alejandro.gametrader.recursos.nav_favoritos
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.TarjetaAnuncio
import com.alejandro.gametrader.ui.componentes.ZonaRecargable
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import com.alejandro.gametrader.ui.pantallas.inicio.anchoMinimoTarjeta
import com.alejandro.gametrader.ui.pantallas.inicio.filaCompleta
import org.jetbrains.compose.resources.stringResource

// Sección Favoritos: los anuncios guardados en el móvil. El corazón los quita de la lista
@Composable
fun PantallaFavoritos(alAbrirAnuncio: (Long) -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { FavoritosViewModel(contenedor.favoritos, contenedor.anuncios) }
    val lista by viewModel.lista.collectAsStateWithLifecycle()
    // Cada vez que se abre la sección, los favoritos se ponen al día con la API
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.actualizar() }

    val favoritos = lista
    if (favoritos == null) {
        EstadoCargando()
        return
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
        if (favoritos.isEmpty()) {
            filaCompleta {
                EstadoVacio(
                    icono = Icons.Outlined.FavoriteBorder,
                    titulo = stringResource(Res.string.favoritos_vacio_titulo),
                    texto = stringResource(Res.string.favoritos_vacio_texto),
                )
            }
        }
        items(favoritos, key = { it.anuncioId }) { favorito ->
            TarjetaAnuncio(
                titulo = favorito.titulo,
                plataforma = favorito.plataforma,
                precio = favorito.precio,
                conservacion = EstadoConservacion.valueOf(favorito.conservacion),
                incluyeCaja = favorito.incluyeCaja,
                incluyeManual = favorito.incluyeManual,
                urlFoto = viewModel.urlFoto(favorito),
                esFavorito = true,
                alPulsarFavorito = { viewModel.quitar(favorito.anuncioId) },
                alPulsar = { alAbrirAnuncio(favorito.anuncioId) },
                estado = EstadoAnuncio.valueOf(favorito.estado),
                precioAnterior = favorito.precioAnterior,
                anuncioId = favorito.anuncioId,
                // Al quitar un favorito, los demás se recolocan con una animación
                modifier = Modifier.animateItem(),
            )
        }
    }
    }
}
