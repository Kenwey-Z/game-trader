package com.alejandro.gametrader.ui.pantallas.vender

import com.alejandro.gametrader.ui.componentes.CampoRegion
import com.alejandro.gametrader.recursos.incluye_insertos
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.Sancion
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.boton_camara
import com.alejandro.gametrader.recursos.boton_galeria
import com.alejandro.gametrader.recursos.boton_guardar_cambios
import com.alejandro.gametrader.recursos.boton_publicar
import com.alejandro.gametrader.recursos.campo_descripcion
import com.alejandro.gametrader.recursos.campo_incluye_caja
import com.alejandro.gametrader.recursos.campo_incluye_manual
import com.alejandro.gametrader.recursos.campo_opcional
import com.alejandro.gametrader.recursos.campo_precio
import com.alejandro.gametrader.recursos.campo_titulo
import com.alejandro.gametrader.recursos.editar_anuncio
import com.alejandro.gametrader.recursos.elegir_opcion
import com.alejandro.gametrader.recursos.filtro_conservacion
import com.alejandro.gametrader.recursos.filtro_modelo
import com.alejandro.gametrader.recursos.filtro_plataforma
import com.alejandro.gametrader.recursos.filtro_tipo
import com.alejandro.gametrader.recursos.fotos_explicacion
import com.alejandro.gametrader.recursos.fotos_titulo
import com.alejandro.gametrader.recursos.modelo_sin_indicar
import com.alejandro.gametrader.recursos.nav_vender
import com.alejandro.gametrader.recursos.quitar_foto
import com.alejandro.gametrader.recursos.sancion_motivo
import com.alejandro.gametrader.recursos.sin_publicar_cuenta_atras
import com.alejandro.gametrader.recursos.sin_publicar_sin_fecha
import com.alejandro.gametrader.recursos.sin_publicar_titulo
import com.alejandro.gametrader.recursos.sugerencias_productos
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.JuegoCatalogoElegido
import com.alejandro.gametrader.ui.componentes.ResultadosCatalogo
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.BotonGirarFoto
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.Chip
import com.alejandro.gametrader.ui.componentes.Desplegable
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.FilaInterruptor
import com.alejandro.gametrader.ui.componentes.GrupoChips
import com.alejandro.gametrader.ui.componentes.OpcionDesplegable
import com.alejandro.gametrader.ui.componentes.formatearCuentaAtras
import com.alejandro.gametrader.ui.componentes.girarFotoDerecha
import com.alejandro.gametrader.ui.componentes.opcionesPlataformas
import com.alejandro.gametrader.ui.componentes.prepararFoto
import com.alejandro.gametrader.ui.componentes.segundosRestantes
import com.alejandro.gametrader.ui.componentes.texto
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import com.alejandro.gametrader.ui.plataforma.rememberLanzadorCamara
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

// Formulario para publicar un anuncio (sección Vender) o editar uno mío (pantalla secundaria).
// Al guardar, avisa con el id del anuncio para abrir su detalle
@Composable
fun PantallaVender(
    anuncioId: Long?,
    alGuardar: (Long) -> Unit,
    alVolver: (() -> Unit)? = null,
    elementoBibliotecaId: Long? = null,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "vender-$anuncioId-$elementoBibliotecaId") {
        VenderViewModel(anuncioId, contenedor.anuncios, contenedor.bibliotecas, contenedor.catalogo, elementoBibliotecaId)
    }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val ambito = rememberCoroutineScope()

    // Las fotos elegidas se leen y se comprimen antes de dárselas al ViewModel
    val alElegirFotos: (List<PlatformFile>) -> Unit = { archivos ->
        ambito.launch { viewModel.anadirFotos(archivos.map { prepararFoto(it) }) }
    }
    val galeria = rememberFilePickerLauncher(
        type = FileKitType.Image,
        mode = FileKitMode.Multiple(maxItems = MAXIMO_FOTOS),
    ) { archivos -> if (archivos != null) alElegirFotos(archivos) }
    val camara = rememberLanzadorCamara { archivo -> if (archivo != null) alElegirFotos(listOf(archivo)) }

    LaunchedEffect(estado.guardadoId) {
        val id = estado.guardadoId ?: return@LaunchedEffect
        // En la sección Vender, el formulario queda vacío para el siguiente anuncio
        if (!viewModel.editando) viewModel.reiniciar()
        alGuardar(id)
    }

    Scaffold(
        topBar = {
            if (alVolver != null) {
                BarraSecundaria(stringResource(if (anuncioId != null) Res.string.editar_anuncio else Res.string.nav_vender), alVolver)
            }
        },
    ) { margenes ->
        when (val carga = estado.carga) {
            EstadoCarga.Cargando -> EstadoCargando(Modifier.padding(margenes))
            is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::reintentarCarga, Modifier.padding(margenes))
            is EstadoCarga.Contenido -> Formulario(
                estado = estado,
                viewModel = viewModel,
                enSeccion = alVolver == null,
                alAbrirGaleria = { galeria.launch() },
                alAbrirCamara = camara,
                modifier = Modifier.padding(margenes),
            )
        }
    }
}

@Composable
private fun Formulario(
    estado: VenderUiState,
    viewModel: VenderViewModel,
    enSeccion: Boolean,
    alAbrirGaleria: () -> Unit,
    // Null si no hay cámara (en el ordenador): entonces no se enseña su botón
    alAbrirCamara: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val margenSuperior = if (enSeccion) WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 16.dp else 8.dp
    val margenInferior = if (enSeccion) espacioInferiorMenu() else 24.dp
    Column(
        modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = margenSuperior, bottom = margenInferior),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (enSeccion) {
            Text(
                stringResource(Res.string.nav_vender),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        val bloqueado = estado.sinPublicar != null && !viewModel.editando
        estado.sinPublicar?.takeIf { bloqueado }?.let { TarjetaSinPublicar(it, viewModel::sinPublicarTerminado) }

        SeccionFotos(estado, viewModel, alAbrirGaleria, alAbrirCamara)

        CampoTexto(
            valor = estado.titulo,
            alCambiar = viewModel::cambiarTitulo,
            etiqueta = stringResource(Res.string.campo_titulo),
            maximo = Limites.TITULO,
            error = estado.errorTitulo,
        )
        // El juego del catálogo elegido, o los juegos del catálogo que coinciden con lo escrito
        val resultadosCatalogo by viewModel.buscador.resultados.collectAsStateWithLifecycle()
        estado.juego?.let { juego ->
            JuegoCatalogoElegido(juego, viewModel.buscador, viewModel::quitarJuego)
        } ?: ResultadosCatalogo(resultadosCatalogo, viewModel.buscador::urlCaratula, viewModel::elegirJuego)
        if (estado.sugerencias.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Text(
                    stringResource(Res.string.sugerencias_productos),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp),
                )
                estado.sugerencias.forEach { producto ->
                    ListItem(
                        headlineContent = { Text(producto.titulo) },
                        supportingContent = { Text("${producto.plataforma} · ${stringResource(producto.tipo.texto())}") },
                        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.clickable { viewModel.elegirSugerencia(producto) },
                    )
                }
            }
        }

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
        // El modelo (Fat, Slim...) solo se pide en las consolas cuya plataforma tiene modelos, y es opcional
        val modelos = estado.plataformas.firstOrNull { it.id == estado.plataformaId }?.modelos.orEmpty()
        if (estado.tipo == TipoProducto.CONSOLA && modelos.isNotEmpty()) {
            Desplegable(
                etiqueta = stringResource(Res.string.campo_opcional, stringResource(Res.string.filtro_modelo)),
                opciones = listOf(OpcionDesplegable<Long?>(null, stringResource(Res.string.modelo_sin_indicar))) +
                    modelos.map { OpcionDesplegable<Long?>(it.id, it.nombre) },
                seleccionado = estado.modeloId,
                alElegir = viewModel::cambiarModelo,
            )
        }
        CampoTexto(
            valor = estado.precio,
            alCambiar = viewModel::cambiarPrecio,
            etiqueta = stringResource(Res.string.campo_precio),
            error = estado.errorPrecio,
            tipoTeclado = KeyboardType.Decimal,
            sufijo = "€",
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
            valor = estado.descripcion,
            alCambiar = viewModel::cambiarDescripcion,
            etiqueta = stringResource(Res.string.campo_opcional, stringResource(Res.string.campo_descripcion)),
            maximo = Limites.DESCRIPCION_ANUNCIO,
            error = estado.errorDescripcion,
            unaLinea = false,
            lineasMinimas = 3,
            accionTeclado = ImeAction.Default,
        )

        estado.error?.let { Aviso(it.texto(), esError = true) }
        BotonPrincipal(
            texto = stringResource(if (viewModel.editando) Res.string.boton_guardar_cambios else Res.string.boton_publicar),
            alPulsar = viewModel::guardar,
            cargando = estado.enviando,
            habilitado = !bloqueado,
        )
        Spacer(Modifier.height(8.dp))
    }
}

// Fotos del anuncio: miniaturas con botones para quitarlas y para girar las nuevas, y botones para añadir de la galería o la cámara
@Composable
private fun SeccionFotos(
    estado: VenderUiState,
    viewModel: VenderViewModel,
    alAbrirGaleria: () -> Unit,
    alAbrirCamara: (() -> Unit)?,
) {
    val ambito = rememberCoroutineScope()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.fotos_titulo, estado.fotos.size, MAXIMO_FOTOS), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(Res.string.fotos_explicacion),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (estado.fotos.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(estado.fotos, key = { it.claveLista() }) { foto ->
                    Box(Modifier.size(104.dp)) {
                        AsyncImage(
                            model = when (foto) {
                                is FotoFormulario.Existente -> viewModel.urlFoto(foto.url)
                                is FotoFormulario.Nueva -> foto.bytes
                            },
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                        )
                        // Solo las nuevas: las ya subidas no se pueden cambiar
                        if (foto is FotoFormulario.Nueva) BotonGirarFoto({ ambito.launch { girarFotoDerecha(foto.bytes)?.let { viewModel.cambiarFotoNueva(foto, it) } } }, Modifier.align(Alignment.BottomEnd))
                        IconButton(onClick = { viewModel.quitarFoto(foto) }, modifier = Modifier.align(Alignment.TopEnd)) {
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
        val hayHueco = estado.fotos.size < MAXIMO_FOTOS
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = alAbrirGaleria, enabled = hayHueco, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                Text(stringResource(Res.string.boton_galeria), modifier = Modifier.padding(start = 8.dp))
            }
            if (alAbrirCamara != null) OutlinedButton(onClick = alAbrirCamara, enabled = hayHueco, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
                Text(stringResource(Res.string.boton_camara), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

private fun FotoFormulario.claveLista(): String = when (this) {
    is FotoFormulario.Existente -> "e$id"
    is FotoFormulario.Nueva -> "n$clave"
}

// Aviso de que el administrador no le deja publicar: el motivo y, si es temporal, una cuenta atrás. Al llegar a
// cero, desaparece y ya se puede publicar
@Composable
private fun TarjetaSinPublicar(sancion: Sancion, alTerminar: () -> Unit) {
    val color = MaterialTheme.colorScheme.onErrorContainer
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(Res.string.sin_publicar_titulo), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            sancion.motivo?.let { Text(stringResource(Res.string.sancion_motivo, it), color = color) }
            val segundos = sancion.segundos
            if (segundos == null) {
                Text(stringResource(Res.string.sin_publicar_sin_fecha), color = color)
            } else {
                val quedan = segundosRestantes(segundos)
                LaunchedEffect(quedan) { if (quedan == 0L) alTerminar() }
                Text(stringResource(Res.string.sin_publicar_cuenta_atras, formatearCuentaAtras(quedan)), color = color, fontWeight = FontWeight.Bold)
            }
        }
    }
}
