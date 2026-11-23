package com.alejandro.gametrader.ui.pantallas.biblioteca

import com.alejandro.gametrader.ui.componentes.CampoJuegoCatalogo
import com.alejandro.gametrader.ui.componentes.BotonRelieve
import com.alejandro.gametrader.ui.componentes.CampoRegion
import com.alejandro.gametrader.recursos.incluye_insertos
import com.alejandro.gametrader.ui.plataforma.rememberLanzadorCamara
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.anadir_objeto
import com.alejandro.gametrader.recursos.boton_camara
import com.alejandro.gametrader.recursos.boton_galeria
import com.alejandro.gametrader.recursos.campo_comentario
import com.alejandro.gametrader.recursos.campo_incluye_caja
import com.alejandro.gametrader.recursos.campo_incluye_manual
import com.alejandro.gametrader.recursos.campo_opcional
import com.alejandro.gametrader.recursos.campo_titulo
import com.alejandro.gametrader.recursos.editar_objeto
import com.alejandro.gametrader.recursos.filtro_conservacion
import com.alejandro.gametrader.recursos.filtro_plataforma
import com.alejandro.gametrader.recursos.filtro_tipo
import com.alejandro.gametrader.recursos.foto_objeto
import com.alejandro.gametrader.recursos.guardar
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.Chip
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.FilaInterruptor
import com.alejandro.gametrader.ui.componentes.Desplegable
import com.alejandro.gametrader.ui.componentes.GrupoChips
import com.alejandro.gametrader.ui.componentes.opcionesPlataformas
import com.alejandro.gametrader.recursos.elegir_opcion
import com.alejandro.gametrader.ui.componentes.BotonGirarFoto
import com.alejandro.gametrader.ui.componentes.girarFotoDerecha
import com.alejandro.gametrader.ui.componentes.prepararFoto
import com.alejandro.gametrader.ui.componentes.texto
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

// Formulario para añadir un objeto a mi biblioteca o editarlo, con una foto opcional. Al guardar, vuelve
@Composable
fun PantallaElemento(elementoId: Long?, alVolver: () -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "elemento-$elementoId") {
        ElementoViewModel(elementoId, contenedor.bibliotecas, contenedor.anuncios, contenedor.catalogo)
    }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val ambito = rememberCoroutineScope()
    val galeria = rememberFilePickerLauncher(type = FileKitType.Image) { archivo ->
        if (archivo != null) ambito.launch { viewModel.elegirFoto(prepararFoto(archivo)) }
    }
    val camara = rememberLanzadorCamara { archivo ->
        if (archivo != null) ambito.launch { viewModel.elegirFoto(prepararFoto(archivo)) }
    }
    LaunchedEffect(estado.guardado) { if (estado.guardado) alVolver() }

    Scaffold(
        topBar = {
            BarraSecundaria(stringResource(if (viewModel.editando) Res.string.editar_objeto else Res.string.anadir_objeto), alVolver)
        },
    ) { margenes ->
        when (val carga = estado.carga) {
            EstadoCarga.Cargando -> EstadoCargando(Modifier.padding(margenes))
            is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::reintentarCarga, Modifier.padding(margenes))
            is EstadoCarga.Contenido -> Column(
                Modifier
                    .fillMaxSize()
                    .padding(margenes)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(stringResource(Res.string.foto_objeto), style = MaterialTheme.typography.titleSmall)
                val modelo: Any? = estado.fotoNueva ?: estado.urlFoto?.let(viewModel::urlFoto)
                if (modelo != null) {
                    Box(Modifier.size(140.dp)) {
                        AsyncImage(
                            model = modelo,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(140.dp).clip(RoundedCornerShape(12.dp)),
                        )
                        // Solo la foto nueva, que aún no se ha subido
                        estado.fotoNueva?.let { bytes ->
                            BotonGirarFoto(
                                { ambito.launch { girarFotoDerecha(bytes)?.let(viewModel::elegirFoto) } },
                                Modifier.align(Alignment.BottomEnd),
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotonRelieve(onClick = { galeria.launch() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                        Text(stringResource(Res.string.boton_galeria), modifier = Modifier.padding(start = 8.dp))
                    }
                    if (camara != null) BotonRelieve(onClick = camara, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
                        Text(stringResource(Res.string.boton_camara), modifier = Modifier.padding(start = 8.dp))
                    }
                }

                // Primero el juego del catálogo (el catálogo solo tiene juegos: con consola o accesorio no se enseña); si no
                // está, el título a mano
                if (estado.tipo == null || estado.tipo == TipoProducto.JUEGO) {
                    CampoJuegoCatalogo(
                        juego = estado.juego,
                        busqueda = estado.busquedaJuego,
                        alBuscar = viewModel::buscarJuego,
                        buscador = viewModel.buscador,
                        alElegir = viewModel::elegirJuego,
                        alQuitar = viewModel::quitarJuego,
                    )
                }
                CampoTexto(estado.titulo, viewModel::cambiarTitulo, stringResource(Res.string.campo_titulo), estado.errorTitulo, maximo = Limites.TITULO)
                GrupoChips(stringResource(Res.string.filtro_tipo), estado.errorTipo) {
                    TipoProducto.entries.forEach { tipo ->
                        Chip(stringResource(tipo.texto()), estado.tipo == tipo) { viewModel.cambiarTipo(tipo) }
                    }
                }
                Desplegable(
                    etiqueta = stringResource(Res.string.filtro_plataforma),
                    opciones = opcionesPlataformas(estado.plataformas),
                    seleccionado = estado.plataformaId,
                    alElegir = { id -> id?.let(viewModel::cambiarPlataforma) },
                    error = estado.errorPlataforma,
                    textoSinElegir = stringResource(Res.string.elegir_opcion),
                )
                GrupoChips(stringResource(Res.string.filtro_conservacion), estado.errorConservacion) {
                    EstadoConservacion.entries.forEach { valor ->
                        Chip(stringResource(valor.texto()), estado.conservacion == valor) { viewModel.cambiarConservacion(valor) }
                    }
                }
                FilaInterruptor(stringResource(Res.string.campo_incluye_caja), estado.incluyeCaja, viewModel::cambiarCaja)
                FilaInterruptor(stringResource(Res.string.campo_incluye_manual), estado.incluyeManual, viewModel::cambiarManual)
                FilaInterruptor(stringResource(Res.string.incluye_insertos), estado.incluyeInsertos, viewModel::cambiarInsertos)
                CampoRegion(estado.region, estado.juego, viewModel::cambiarRegion)
                CampoTexto(
                    valor = estado.comentario,
                    alCambiar = viewModel::cambiarComentario,
                    etiqueta = stringResource(Res.string.campo_opcional, stringResource(Res.string.campo_comentario)),
                    maximo = Limites.COMENTARIO_BIBLIOTECA,
                    error = estado.errorComentario,
                    unaLinea = false,
                    lineasMinimas = 2,
                    accionTeclado = ImeAction.Default,
                )
                estado.error?.let { Aviso(it.texto(), esError = true) }
                BotonPrincipal(stringResource(Res.string.guardar), viewModel::guardar, cargando = estado.enviando)
            }
        }
    }
}
