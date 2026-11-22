package com.alejandro.gametrader.ui.pantallas.detalle

import com.alejandro.gametrader.ui.componentes.BotonRedondoRelieve
import com.alejandro.gametrader.ui.componentes.SeparadorRelieve
import com.alejandro.gametrader.ui.componentes.BotonRelieve
import com.alejandro.gametrader.recursos.con_insertos
import com.alejandro.gametrader.recursos.region_sin_indicar
import com.alejandro.gametrader.recursos.campo_region
import com.alejandro.gametrader.recursos.filtro_completitud
import com.alejandro.gametrader.modelo.completitudDe
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.boton_hacer_oferta
import com.alejandro.gametrader.recursos.chat_enviar_mensaje
import com.alejandro.gametrader.recursos.detalle_descripcion
import com.alejandro.gametrader.recursos.detalle_foto
import com.alejandro.gametrader.recursos.detalle_no_disponible_aviso
import com.alejandro.gametrader.recursos.detalle_publicado
import com.alejandro.gametrader.recursos.detalle_reservado_aviso
import com.alejandro.gametrader.recursos.detalle_sin_descripcion
import com.alejandro.gametrader.recursos.detalle_titulo
import com.alejandro.gametrader.recursos.detalle_vendedor
import com.alejandro.gametrader.recursos.favorito_anadir
import com.alejandro.gametrader.recursos.favorito_quitar
import com.alejandro.gametrader.recursos.filtro_conservacion
import com.alejandro.gametrader.recursos.filtro_modelo
import com.alejandro.gametrader.recursos.filtro_plataforma
import com.alejandro.gametrader.recursos.filtro_tipo
import com.alejandro.gametrader.recursos.oferta_enviada
import com.alejandro.gametrader.recursos.oferta_explicacion
import com.alejandro.gametrader.recursos.oferta_pendiente_aviso
import com.alejandro.gametrader.recursos.precio
import com.alejandro.gametrader.recursos.reportar_anuncio
import com.alejandro.gametrader.recursos.ver_foto
import com.alejandro.gametrader.ui.componentes.Avatar
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.BloqueCargando
import com.alejandro.gametrader.ui.componentes.BotonPrincipal
import com.alejandro.gametrader.ui.componentes.DialogoOferta
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EtiquetaEstado
import com.alejandro.gametrader.ui.componentes.FlechasFotos
import com.alejandro.gametrader.ui.componentes.FotoRemota
import com.alejandro.gametrader.ui.componentes.FotoSinImagen
import com.alejandro.gametrader.ui.componentes.FotosVistas
import com.alejandro.gametrader.ui.componentes.MenuAccionesAnuncio
import com.alejandro.gametrader.ui.componentes.MenuReportar
import com.alejandro.gametrader.ui.componentes.VisorFotos
import com.alejandro.gametrader.ui.componentes.formatearFecha
import com.alejandro.gametrader.ui.componentes.formatearImporte
import com.alejandro.gametrader.ui.componentes.fotoCompartida
import com.alejandro.gametrader.ui.componentes.nombrePlataforma
import com.alejandro.gametrader.ui.componentes.texto
import com.alejandro.gametrader.ui.componentes.textoCajaManual
import org.jetbrains.compose.resources.stringResource

// A partir de este ancho, el detalle se muestra en dos columnas: fotos a la izquierda y datos a la derecha
private val ANCHO_DOS_COLUMNAS = 600.dp

// Detalle de un anuncio. Si es mío, el menú de la barra permite editarlo, cambiar su estado o borrarlo;
// si no, se puede hacer una oferta
@Composable
fun PantallaDetalle(
    anuncioId: Long,
    alVolver: () -> Unit,
    alEditar: (Long) -> Unit,
    alAbrirVendedor: ((Long) -> Unit)? = null,
    alAbrirChat: ((usuarioId: Long, nombre: String) -> Unit)? = null,
    alReportar: ((anuncioId: Long) -> Unit)? = null,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "detalle-$anuncioId") {
        DetalleViewModel(anuncioId, contenedor.anuncios, contenedor.favoritos, contenedor.sesion, contenedor.ofertas)
    }
    val estado by viewModel.anuncio.collectAsStateWithLifecycle()
    val esFavorito by viewModel.esFavorito.collectAsStateWithLifecycle()
    val errorAccion by viewModel.errorAccion.collectAsStateWithLifecycle()
    val borrado by viewModel.borrado.collectAsStateWithLifecycle()
    val oferta by viewModel.oferta.collectAsStateWithLifecycle()
    LaunchedEffect(borrado) { if (borrado) alVolver() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }

    val anuncioCargado = (estado as? EstadoCarga.Contenido)?.datos
    if (oferta.dialogoAbierto && anuncioCargado != null) {
        DialogoOferta(
            explicacion = stringResource(Res.string.oferta_explicacion, formatearImporte(anuncioCargado.precio)),
            enviando = oferta.enviando,
            error = oferta.error,
            alEnviar = viewModel::hacerOferta,
            alCancelar = viewModel::cerrarDialogoOferta,
        )
    }

    Scaffold(
        topBar = {
            BarraSecundaria(stringResource(Res.string.detalle_titulo), alVolver) {
                val cargado = (estado as? EstadoCarga.Contenido)?.datos
                if (cargado != null && viewModel.esMio(cargado)) {
                    MenuAccionesAnuncio(
                        anuncio = cargado,
                        alEditar = { alEditar(cargado.id) },
                        alCambiarEstado = viewModel::cambiarEstado,
                        alBorrar = viewModel::borrar,
                    )
                }
                if (estado is EstadoCarga.Contenido) {
                    BotonRedondoRelieve(onClick = viewModel::alternarFavorito) {
                        Icon(
                            if (esFavorito) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(
                                if (esFavorito) Res.string.favorito_quitar else Res.string.favorito_anadir,
                            ),
                        )
                    }
                }
                // Los anuncios de otros se pueden reportar, desde el menú "⋮" (a la derecha del corazón)
                if (cargado != null && !viewModel.esMio(cargado) && alReportar != null) {
                    MenuReportar(stringResource(Res.string.reportar_anuncio)) { alReportar(cargado.id) }
                }
            }
        },
    ) { margenes ->
        Box(Modifier.fillMaxSize().padding(margenes)) {
            when (val carga = estado) {
                EstadoCarga.Cargando -> CargandoConFoto(anuncioId)
                is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::cargar)
                is EstadoCarga.Contenido -> {
                    val anuncio = carga.datos
                    val esMio = viewModel.esMio(anuncio)
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        if (maxWidth >= ANCHO_DOS_COLUMNAS) {
                            Row(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                Box(Modifier.weight(1f).padding(vertical = 16.dp)) {
                                    CarruselFotos(viewModel.urlsFotos(anuncio), anuncio.titulo, anuncio.id)
                                }
                                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding()) {
                                    errorAccion?.let { Aviso(it.texto(), esError = true) }
                                    DatosAnuncio(anuncio, alAbrirVendedor)
                                    if (!esMio) SeccionOferta(anuncio, oferta, viewModel::abrirDialogoOferta)
                                    if (!esMio && alAbrirChat != null) BotonMensaje { alAbrirChat(anuncio.vendedor.id, anuncio.vendedor.nombre) }
                                }
                            }
                        } else {
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
                                CarruselFotos(viewModel.urlsFotos(anuncio), anuncio.titulo, anuncio.id)
                                Column(Modifier.padding(horizontal = 20.dp)) {
                                    errorAccion?.let { Aviso(it.texto(), esError = true) }
                                    DatosAnuncio(anuncio, alAbrirVendedor)
                                    if (!esMio) SeccionOferta(anuncio, oferta, viewModel::abrirDialogoOferta)
                                    if (!esMio && alAbrirChat != null) BotonMensaje { alAbrirChat(anuncio.vendedor.id, anuncio.vendedor.nombre) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Fotos deslizables, con unos puntos debajo que indican cuál se está viendo. Al tocar una, se abre a pantalla
// completa en el visor, en esa misma foto
// Mientras carga el anuncio: si su foto ya se vio en una tarjeta, se enseña enseguida (y a ella llega la foto que vuela
// desde la tarjeta), con un esqueleto en lugar de los datos. Si no, la rueda de carga de siempre
@Composable
private fun CargandoConFoto(anuncioId: Long) {
    val url = FotosVistas.de(anuncioId)
    if (url == null) {
        EstadoCargando()
        return
    }
    val foto = @Composable {
        FotoRemota(
            url = url,
            descripcion = null,
            modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).fotoCompartida(anuncioId),
        )
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= ANCHO_DOS_COLUMNAS) {
            Row(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Box(Modifier.weight(1f).padding(vertical = 16.dp)) { foto() }
                Box(Modifier.weight(1f)) { EsqueletoDatos() }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                foto()
                Box(Modifier.padding(horizontal = 20.dp)) { EsqueletoDatos() }
            }
        }
    }
}

// La forma de los datos del anuncio (título, precio y unas líneas) mientras llegan
@Composable
private fun EsqueletoDatos() {
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BloqueCargando(Modifier.fillMaxWidth(0.75f), altura = 28.dp)
        BloqueCargando(Modifier.fillMaxWidth(0.35f), altura = 24.dp)
        BloqueCargando(Modifier.fillMaxWidth(0.9f))
        BloqueCargando(Modifier.fillMaxWidth(0.8f))
        BloqueCargando(Modifier.fillMaxWidth(0.6f))
    }
}

@Composable
private fun CarruselFotos(urls: List<String>, titulo: String, anuncioId: Long) {
    var ampliada by rememberSaveable { mutableStateOf<Int?>(null) }
    ampliada?.let { VisorFotos(urls, inicial = it, alCerrar = { ampliada = null }) }
    if (urls.isEmpty()) {
        FotoSinImagen(Modifier.fillMaxWidth().aspectRatio(4f / 3f).fotoCompartida(anuncioId).clip(RoundedCornerShape(16.dp)))
        return
    }
    val estadoPaginas = rememberPagerState { urls.size }
    Column {
        // Aquí llega la foto que vuela desde la tarjeta del anuncio
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f).fotoCompartida(anuncioId)) {
            HorizontalPager(state = estadoPaginas, modifier = Modifier.fillMaxSize()) { pagina ->
                val descripcion = stringResource(Res.string.detalle_foto, pagina + 1, urls.size)
                FotoRemota(
                    url = urls[pagina],
                    descripcion = "$titulo. $descripcion",
                    modifier = Modifier.fillMaxSize().clickable(onClickLabel = stringResource(Res.string.ver_foto)) { ampliada = pagina },
                )
            }
            // En el ordenador, flechas para pasar las fotos con el ratón
            FlechasFotos(estadoPaginas)
        }
        if (urls.size > 1) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(urls.size) { indice ->
                    val actual = indice == estadoPaginas.currentPage
                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (actual) 10.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (actual) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DatosAnuncio(anuncio: Anuncio, alAbrirVendedor: ((Long) -> Unit)?) {
    Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (anuncio.estado != EstadoAnuncio.DISPONIBLE) EtiquetaEstado(anuncio.estado)
        Text(anuncio.titulo, style = MaterialTheme.typography.headlineMedium)
        Text(
            stringResource(Res.string.precio, formatearImporte(anuncio.precio)),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )

        // Un anuncio que no está disponible no admite ofertas: se explica por qué
        when (anuncio.estado) {
            EstadoAnuncio.DISPONIBLE -> Unit
            EstadoAnuncio.RESERVADO -> Aviso(stringResource(Res.string.detalle_reservado_aviso))
            else -> Aviso(stringResource(Res.string.detalle_no_disponible_aviso))
        }

        DatoFila(stringResource(Res.string.filtro_plataforma), nombrePlataforma(anuncio.plataforma))
        anuncio.modelo?.let { DatoFila(stringResource(Res.string.filtro_modelo), it) }
        DatoFila(stringResource(Res.string.filtro_tipo), stringResource(anuncio.tipo.texto()))
        DatoFila(
            stringResource(Res.string.filtro_conservacion),
            stringResource(anuncio.conservacion.texto()) + " · " +
                stringResource(textoCajaManual(anuncio.incluyeCaja, anuncio.incluyeManual)),
        )
        // Ficha retro: lo completo que está (y si lleva insertos) y su región
        DatoFila(
            stringResource(Res.string.filtro_completitud),
            stringResource(completitudDe(anuncio.conservacion, anuncio.incluyeCaja, anuncio.incluyeManual).texto()) +
                (if (anuncio.incluyeInsertos) " · " + stringResource(Res.string.con_insertos) else ""),
        )
        DatoFila(stringResource(Res.string.campo_region), stringResource(anuncio.region?.texto() ?: Res.string.region_sin_indicar))

        SeparadorRelieve()
        Text(stringResource(Res.string.detalle_descripcion), style = MaterialTheme.typography.titleMedium)
        Text(
            anuncio.descripcion ?: stringResource(Res.string.detalle_sin_descripcion),
            style = MaterialTheme.typography.bodyLarge,
            color = if (anuncio.descripcion == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            stringResource(Res.string.detalle_publicado, formatearFecha(anuncio.fechaPublicacion)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SeparadorRelieve()
        Text(stringResource(Res.string.detalle_vendedor), style = MaterialTheme.typography.titleMedium)
        FilaVendedor(anuncio, alAbrirVendedor)
        Spacer(Modifier.height(8.dp))
    }
}

// El vendedor, con su ciudad. Si se puede abrir su perfil público, la fila entera se puede pulsar
@Composable
private fun FilaVendedor(anuncio: Anuncio, alAbrirVendedor: ((Long) -> Unit)?) {
    val vendedor = anuncio.vendedor
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(if (alAbrirVendedor != null) Modifier.clickable { alAbrirVendedor(vendedor.id) } else Modifier)
            .padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) { contentDescription = listOfNotNull(vendedor.nombre, vendedor.ciudad).joinToString(", ") },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(vendedor.nombre, vendedor.fotoUrl, Modifier.size(48.dp))
        Column(Modifier.weight(1f)) {
            Text(vendedor.nombre, style = MaterialTheme.typography.titleMedium)
            vendedor.ciudad?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (alAbrirVendedor != null) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
    }
}

@Composable
private fun DatoFila(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.4f),
        )
        Text(valor, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(0.6f))
    }
}

// Botón "Hacer oferta" para un anuncio disponible que no es mío. Si ya tengo una oferta pendiente,
// en su lugar se explica por qué no puedo hacer otra
@Composable
private fun SeccionOferta(anuncio: Anuncio, oferta: OfertaDetalleUiState, alAbrirDialogo: () -> Unit) {
    if (anuncio.estado != EstadoAnuncio.DISPONIBLE) return
    Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            oferta.enviada -> Aviso(stringResource(Res.string.oferta_enviada))
            oferta.tengoPendiente -> Aviso(stringResource(Res.string.oferta_pendiente_aviso))
            else -> BotonPrincipal(stringResource(Res.string.boton_hacer_oferta), alAbrirDialogo)
        }
    }
}

// "Enviar mensaje" al vendedor, para preguntarle por el anuncio antes de hacer una oferta
@Composable
private fun BotonMensaje(alPulsar: () -> Unit) {
    BotonRelieve(onClick = alPulsar, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(Res.string.chat_enviar_mensaje), modifier = Modifier.padding(start = 8.dp))
    }
}
