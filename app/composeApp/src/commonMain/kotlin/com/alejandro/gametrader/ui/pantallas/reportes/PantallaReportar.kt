package com.alejandro.gametrader.ui.pantallas.reportes

import com.alejandro.gametrader.ui.componentes.BotonRedondoRelieve
import com.alejandro.gametrader.ui.componentes.BotonRelieve
import com.alejandro.gametrader.ui.plataforma.rememberLanzadorCamara
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.CategoriaReporte
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.TipoReporte
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.ayuda_descripcion_otro
import com.alejandro.gametrader.recursos.boton_camara
import com.alejandro.gametrader.recursos.boton_enviar
import com.alejandro.gametrader.recursos.boton_galeria
import com.alejandro.gametrader.recursos.campo_asunto
import com.alejandro.gametrader.recursos.campo_descripcion
import com.alejandro.gametrader.recursos.campo_motivo_reporte
import com.alejandro.gametrader.recursos.fotos_titulo
import com.alejandro.gametrader.recursos.mis_reportes
import com.alejandro.gametrader.recursos.quitar_foto
import com.alejandro.gametrader.recursos.reportar_explicacion_anuncio
import com.alejandro.gametrader.recursos.reportar_explicacion_app
import com.alejandro.gametrader.recursos.reportar_explicacion_usuario
import com.alejandro.gametrader.recursos.reporte_enviado
import com.alejandro.gametrader.recursos.volver
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.BotonGirarFoto
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.Desplegable
import com.alejandro.gametrader.ui.componentes.OpcionDesplegable
import com.alejandro.gametrader.ui.componentes.girarFotoDerecha
import com.alejandro.gametrader.ui.componentes.prepararFoto
import com.alejandro.gametrader.ui.componentes.texto
import com.alejandro.gametrader.ui.componentes.tituloFormulario
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

// Formulario para reportar un anuncio, un usuario o un problema de la app. Al enviarlo se da las gracias y se
// puede ir a "Mis reportes"
@Composable
fun PantallaReportar(
    tipo: TipoReporte,
    anuncioId: Long?,
    usuarioId: Long?,
    alVolver: () -> Unit,
    alVerMisReportes: () -> Unit,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "reportar-$tipo-$anuncioId-$usuarioId") { ReportarViewModel(tipo, anuncioId, usuarioId, contenedor.reportes) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val ambito = rememberCoroutineScope()

    // Las fotos elegidas se leen y se comprimen antes de dárselas al ViewModel
    val alElegirFotos: (List<PlatformFile>) -> Unit = { archivos ->
        ambito.launch { viewModel.anadirFotos(archivos.map { prepararFoto(it) }) }
    }
    val galeria = rememberFilePickerLauncher(
        type = FileKitType.Image,
        mode = FileKitMode.Multiple(maxItems = MAXIMO_FOTOS_REPORTE),
    ) { archivos -> if (archivos != null) alElegirFotos(archivos) }
    val camara = rememberLanzadorCamara { archivo -> if (archivo != null) alElegirFotos(listOf(archivo)) }

    Scaffold(topBar = { BarraSecundaria(stringResource(tipo.tituloFormulario()), alVolver) }) { margenes ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(margenes)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (estado.enviado) {
                Aviso(stringResource(Res.string.reporte_enviado))
                BotonPrincipal(texto = stringResource(Res.string.mis_reportes), alPulsar = alVerMisReportes)
                BotonRelieve(onClick = alVolver, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(Res.string.volver))
                }
                return@Column
            }
            Text(
                stringResource(
                    when (tipo) {
                        TipoReporte.ANUNCIO -> Res.string.reportar_explicacion_anuncio
                        TipoReporte.USUARIO -> Res.string.reportar_explicacion_usuario
                        TipoReporte.APP -> Res.string.reportar_explicacion_app
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Desplegable(
                etiqueta = stringResource(Res.string.campo_motivo_reporte),
                opciones = tipo.categorias.map { OpcionDesplegable<CategoriaReporte?>(it, stringResource(it.texto())) },
                seleccionado = estado.categoria,
                alElegir = { it?.let(viewModel::elegirCategoria) },
                error = estado.errorCategoria,
            )
            CampoTexto(
                valor = estado.asunto,
                alCambiar = viewModel::cambiarAsunto,
                etiqueta = stringResource(Res.string.campo_asunto),
                error = estado.errorAsunto,
                maximo = Limites.ASUNTO_REPORTE,
            )
            CampoTexto(
                valor = estado.descripcion,
                alCambiar = viewModel::cambiarDescripcion,
                etiqueta = stringResource(Res.string.campo_descripcion),
                error = estado.errorDescripcion,
                unaLinea = false,
                lineasMinimas = 4,
                accionTeclado = ImeAction.Default,
                maximo = Limites.DESCRIPCION_REPORTE,
                ayuda = if (estado.categoria == CategoriaReporte.OTRO) stringResource(Res.string.ayuda_descripcion_otro) else null,
            )
            FotosReporte(
                fotos = estado.fotos,
                alQuitar = viewModel::quitarFoto,
                alGirar = { foto -> ambito.launch { girarFotoDerecha(foto.bytes)?.let { viewModel.cambiarFoto(foto, it) } } },
                alAbrirGaleria = { galeria.launch() },
                alAbrirCamara = camara,
            )
            estado.error?.let { Aviso(it.texto(), esError = true) }
            BotonPrincipal(texto = stringResource(Res.string.boton_enviar), alPulsar = viewModel::enviar, cargando = estado.enviando)
        }
    }
}

// Miniaturas de las fotos, con botones para quitarlas y girarlas, y botones para añadir de la galería o la cámara
@Composable
private fun FotosReporte(
    fotos: List<FotoReporte>,
    alQuitar: (FotoReporte) -> Unit,
    alGirar: (FotoReporte) -> Unit,
    alAbrirGaleria: () -> Unit,
    // Null si no hay cámara (en el ordenador): entonces no se enseña su botón
    alAbrirCamara: (() -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.fotos_titulo, fotos.size, MAXIMO_FOTOS_REPORTE), style = MaterialTheme.typography.titleSmall)
        if (fotos.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(fotos, key = { it.clave }) { foto ->
                    Box(Modifier.size(104.dp)) {
                        AsyncImage(
                            model = foto.bytes,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                        )
                        BotonGirarFoto({ alGirar(foto) }, Modifier.align(Alignment.BottomEnd))
                        BotonRedondoRelieve(onClick = { alQuitar(foto) }, modifier = Modifier.align(Alignment.TopEnd)) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(Res.string.quitar_foto),
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                    .padding(4.dp),
                            )
                        }
                    }
                }
            }
        }
        val hayHueco = fotos.size < MAXIMO_FOTOS_REPORTE
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonRelieve(onClick = alAbrirGaleria, enabled = hayHueco, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                Text(stringResource(Res.string.boton_galeria), modifier = Modifier.padding(start = 8.dp))
            }
            if (alAbrirCamara != null) BotonRelieve(onClick = alAbrirCamara, enabled = hayHueco, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
                Text(stringResource(Res.string.boton_camara), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
