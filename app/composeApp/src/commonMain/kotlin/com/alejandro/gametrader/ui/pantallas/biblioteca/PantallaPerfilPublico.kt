package com.alejandro.gametrader.ui.pantallas.biblioteca

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.ElementoBiblioteca
import com.alejandro.gametrader.modelo.Valoracion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.anuncios_activos
import com.alejandro.gametrader.recursos.biblioteca_de
import com.alejandro.gametrader.recursos.biblioteca_vacia
import com.alejandro.gametrader.recursos.boton_hacer_oferta
import com.alejandro.gametrader.recursos.boton_valorar
import com.alejandro.gametrader.recursos.no_acepta_ofertas
import com.alejandro.gametrader.recursos.objetos_biblioteca
import org.jetbrains.compose.resources.pluralStringResource
import com.alejandro.gametrader.recursos.oferta_biblioteca_explicacion
import com.alejandro.gametrader.recursos.oferta_enviada
import com.alejandro.gametrader.recursos.perfil_publico
import com.alejandro.gametrader.recursos.sin_anuncios_activos
import com.alejandro.gametrader.recursos.sin_valoraciones
import com.alejandro.gametrader.recursos.valoraciones
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.DialogoOferta
import com.alejandro.gametrader.ui.componentes.DialogoValoracion
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.Estrellas
import com.alejandro.gametrader.ui.componentes.ResumenValoracion
import com.alejandro.gametrader.ui.pantallas.amigos.BotonesAmistad
import com.alejandro.gametrader.ui.componentes.TarjetaAnuncio
import com.alejandro.gametrader.ui.componentes.TarjetaElemento
import com.alejandro.gametrader.ui.componentes.formatearFecha
import com.alejandro.gametrader.ui.pantallas.perfil.Inicial
import org.jetbrains.compose.resources.stringResource

// Perfil público de un usuario: nombre, ciudad, valoración media, su biblioteca, sus anuncios activos
// y las valoraciones recibidas
@Composable
fun PantallaPerfilPublico(
    usuarioId: Long,
    alVolver: () -> Unit,
    alAbrirAnuncio: (Long) -> Unit,
    alAbrirChat: (usuarioId: Long, nombre: String) -> Unit,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "perfil-$usuarioId") {
        PerfilPublicoViewModel(usuarioId, contenedor.bibliotecas, contenedor.ofertas, contenedor.sesion)
    }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Scaffold(topBar = { BarraSecundaria(stringResource(Res.string.perfil_publico), alVolver) }) { margenes ->
        Box(Modifier.fillMaxSize().padding(margenes)) {
            when (val carga = estado.datos) {
                EstadoCarga.Cargando -> EstadoCargando()
                is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::cargar)
                is EstadoCarga.Contenido -> {
                    val datos = carga.datos
                    val perfil = datos.perfil
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        item {
                            Row(
                                Modifier.fillMaxWidth().padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Inicial(perfil.nombre)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(perfil.nombre, style = MaterialTheme.typography.headlineMedium)
                                    perfil.ciudad?.let {
                                        Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    ResumenValoracion(perfil.valoracionMedia, perfil.numeroValoraciones)
                                }
                            }
                            if (!viewModel.esMiPerfil) {
                                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BotonesAmistad(usuarioId, perfil.nombre, alAbrirChat)
                                    OutlinedButton(onClick = viewModel::abrirValoracion, modifier = Modifier.fillMaxWidth()) {
                                        Text(stringResource(Res.string.boton_valorar))
                                    }
                                    if (!perfil.aceptaOfertasBiblioteca) Aviso(stringResource(Res.string.no_acepta_ofertas))
                                }
                            }
                        }

                        item { TituloSeccion(stringResource(Res.string.biblioteca_de) + " · " + pluralStringResource(Res.plurals.objetos_biblioteca, perfil.objetosBiblioteca.toInt(), perfil.objetosBiblioteca.toInt())) }
                        item {
                            if (datos.biblioteca.isEmpty()) {
                                TextoVacio(stringResource(Res.string.biblioteca_vacia))
                            } else {
                                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(datos.biblioteca, key = { it.id }) { elemento ->
                                        TarjetaElemento(
                                            elemento = elemento,
                                            urlFoto = elemento.fotoUrl?.let(viewModel::urlFoto),
                                            modifier = Modifier.width(180.dp),
                                        ) {
                                            AccionOferta(
                                                elemento = elemento,
                                                visible = !viewModel.esMiPerfil && perfil.aceptaOfertasBiblioteca,
                                                enviada = elemento.id in estado.ofertasEnviadas,
                                                alOfertar = { viewModel.abrirOferta(elemento) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item { TituloSeccion(stringResource(Res.string.anuncios_activos)) }
                        item {
                            if (datos.anuncios.isEmpty()) {
                                TextoVacio(stringResource(Res.string.sin_anuncios_activos))
                            } else {
                                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(datos.anuncios, key = { it.id }) { anuncio ->
                                        TarjetaAnuncio(
                                            titulo = anuncio.titulo,
                                            plataforma = anuncio.plataforma,
                                            precio = anuncio.precio,
                                            conservacion = anuncio.conservacion,
                                            incluyeCaja = anuncio.incluyeCaja,
                                            incluyeManual = anuncio.incluyeManual,
                                            urlFoto = anuncio.fotoPrincipal?.let { viewModel.urlFoto(it.url) },
                                            estado = anuncio.estado,
                                            alPulsar = { alAbrirAnuncio(anuncio.id) },
                                            modifier = Modifier.width(170.dp),
                                        )
                                    }
                                }
                            }
                        }

                        item { TituloSeccion(stringResource(Res.string.valoraciones)) }
                        if (datos.valoraciones.isEmpty()) {
                            item { TextoVacio(stringResource(Res.string.sin_valoraciones)) }
                        }
                        items(datos.valoraciones, key = { it.id }) { valoracion -> FilaValoracion(valoracion) }
                    }
                }
            }
        }
    }

    if (estado.valorando) {
        val anterior = viewModel.miValoracion()
        DialogoValoracion(
            puntuacionInicial = anterior?.puntuacion ?: 0,
            comentarioInicial = anterior?.comentario.orEmpty(),
            enviando = estado.enviandoValoracion,
            error = estado.errorValoracion,
            alEnviar = viewModel::valorar,
            alCancelar = viewModel::cerrarValoracion,
        )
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

// Debajo de cada objeto: "Hacer oferta" si el dueño las acepta, o "Oferta enviada" si ya la he hecho
@Composable
private fun AccionOferta(elemento: ElementoBiblioteca, visible: Boolean, enviada: Boolean, alOfertar: () -> Unit) {
    if (!visible) return
    if (enviada) {
        Text(stringResource(Res.string.oferta_enviada), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        TextButton(onClick = alOfertar, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.boton_hacer_oferta))
        }
    }
}

@Composable
private fun FilaValoracion(valoracion: Valoracion) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Estrellas(valoracion.puntuacion.toDouble(), tamano = 16.dp)
            Text(
                valoracion.autor.nombre + " · " + formatearFecha(valoracion.fecha),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        valoracion.comentario?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun TituloSeccion(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp))
}

@Composable
private fun TextoVacio(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp),
    )
}
