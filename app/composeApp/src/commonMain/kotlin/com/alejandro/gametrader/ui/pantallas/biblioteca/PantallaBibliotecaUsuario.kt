package com.alejandro.gametrader.ui.pantallas.biblioteca

import com.alejandro.gametrader.ui.componentes.BotonTextoRelieve
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.biblioteca_de_usuario
import com.alejandro.gametrader.recursos.biblioteca_vacia
import com.alejandro.gametrader.recursos.boton_hacer_oferta
import com.alejandro.gametrader.recursos.coleccion
import com.alejandro.gametrader.recursos.no_acepta_ofertas
import com.alejandro.gametrader.recursos.oferta_biblioteca_explicacion
import com.alejandro.gametrader.recursos.oferta_enviada
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.DialogoOferta
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.FilaFavoritos
import com.alejandro.gametrader.ui.componentes.TarjetaElemento
import com.alejandro.gametrader.ui.pantallas.inicio.filaCompleta
import org.jetbrains.compose.resources.stringResource

// Biblioteca de otro usuario en su propia pantalla: sus juegos favoritos destacados arriba y debajo
// toda su colección. Si el dueño las acepta, debajo de cada objeto se puede hacer una oferta
@Composable
fun PantallaBibliotecaUsuario(usuarioId: Long, nombre: String, alVolver: () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "biblioteca-$usuarioId") {
        BibliotecaUsuarioViewModel(usuarioId, contenedor.bibliotecas, contenedor.ofertas, contenedor.sesion)
    }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Scaffold(topBar = { BarraSecundaria(stringResource(Res.string.biblioteca_de_usuario, nombre), alVolver) }) { margenes ->
        Box(Modifier.fillMaxSize().padding(margenes)) {
            when (val carga = estado.datos) {
                EstadoCarga.Cargando -> EstadoCargando()
                is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::cargar)
                is EstadoCarga.Contenido -> if (carga.datos.elementos.isEmpty()) {
                    EstadoVacio(
                        icono = Icons.Outlined.CollectionsBookmark,
                        titulo = stringResource(Res.string.biblioteca_de_usuario, nombre),
                        texto = stringResource(Res.string.biblioteca_vacia),
                    )
                } else {
                    val (perfil, elementos) = carga.datos
                    val puedeOfertar = !viewModel.esMiBiblioteca && perfil.aceptaOfertasBiblioteca
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(ANCHO_MINIMO_OBJETO),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        val favoritos = elementos.filter { it.destacado }
                        if (favoritos.isNotEmpty()) {
                            filaCompleta { FilaFavoritos(favoritos, viewModel::urlFoto) }
                        }
                        if (!viewModel.esMiBiblioteca && !perfil.aceptaOfertasBiblioteca) {
                            filaCompleta { Aviso(stringResource(Res.string.no_acepta_ofertas)) }
                        }
                        filaCompleta {
                            Text(stringResource(Res.string.coleccion), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
                        }
                        items(elementos, key = { it.id }) { elemento ->
                            TarjetaElemento(elemento = elemento, urlFoto = viewModel.urlFoto(elemento)) {
                                if (puedeOfertar) {
                                    AccionOferta(
                                        enviada = elemento.id in estado.ofertasEnviadas,
                                        alOfertar = { viewModel.abrirOferta(elemento) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (estado.ofertandoA != null) {
        DialogoOferta(
            explicacion = stringResource(Res.string.oferta_biblioteca_explicacion),
            enviando = estado.enviandoOferta,
            error = estado.errorOferta,
            alEnviar = viewModel::ofertar,
            alCancelar = viewModel::cerrarOferta,
        )
    }
}

// Debajo de cada objeto: "Hacer oferta", o "Oferta enviada" si ya la he hecho
@Composable
private fun AccionOferta(enviada: Boolean, alOfertar: () -> Unit) {
    if (enviada) {
        Text(stringResource(Res.string.oferta_enviada), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        BotonTextoRelieve(onClick = alOfertar, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.boton_hacer_oferta))
        }
    }
}
