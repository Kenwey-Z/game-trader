package com.alejandro.gametrader.ui.pantallas.deseos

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
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.CondicionesDeseo
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.anuncios_juego_vacio
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.TarjetaAnuncio
import com.alejandro.gametrader.ui.pantallas.inicio.anchoMinimoTarjeta
import org.jetbrains.compose.resources.stringResource

// Anuncios a la venta de un juego de la lista de deseos, en la misma cuadrícula que el catálogo
@Composable
fun PantallaAnunciosJuego(
    titulo: String,
    plataformaId: Long,
    condiciones: CondicionesDeseo,
    alVolver: () -> Unit,
    alAbrirAnuncio: (Long) -> Unit,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "anuncios-$titulo-$plataformaId-$condiciones") {
        AnunciosJuegoViewModel(titulo, plataformaId, contenedor.anuncios, contenedor.sesion, condiciones)
    }
    val resultado by viewModel.resultado.collectAsStateWithLifecycle()

    Scaffold(topBar = { BarraSecundaria(titulo, alVolver) }) { margenes ->
        Box(Modifier.fillMaxSize().padding(margenes)) {
            when (val carga = resultado) {
                EstadoCarga.Cargando -> EstadoCargando()
                is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::cargar)
                is EstadoCarga.Contenido -> if (carga.datos.isEmpty()) {
                    EstadoVacio(icono = Icons.Outlined.SearchOff, titulo = titulo, texto = stringResource(Res.string.anuncios_juego_vacio))
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(anchoMinimoTarjeta()),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        items(carga.datos, key = { it.id }) { anuncio ->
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
                                alPulsar = { alAbrirAnuncio(anuncio.id) },
                                anuncioId = anuncio.id,
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}
