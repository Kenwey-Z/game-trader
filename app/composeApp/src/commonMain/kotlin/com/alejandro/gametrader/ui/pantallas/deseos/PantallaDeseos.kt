package com.alejandro.gametrader.ui.pantallas.deseos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.LocalContenedor
import androidx.compose.ui.text.input.KeyboardType
import com.alejandro.gametrader.modelo.Completitud
import com.alejandro.gametrader.modelo.Deseo
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.recursos.campo_completitud_minima
import com.alejandro.gametrader.recursos.campo_precio_maximo
import com.alejandro.gametrader.recursos.campo_region
import com.alejandro.gametrader.recursos.deseo_al_menos
import com.alejandro.gametrader.recursos.deseo_condiciones
import com.alejandro.gametrader.recursos.deseo_hasta
import com.alejandro.gametrader.ui.componentes.formatearImporte
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.accion_quitar
import com.alejandro.gametrader.recursos.anadir_deseo_titulo
import com.alejandro.gametrader.recursos.boton_anadir_deseo
import com.alejandro.gametrader.recursos.campo_titulo
import com.alejandro.gametrader.recursos.cancelar
import com.alejandro.gametrader.recursos.deseo_a_la_venta
import com.alejandro.gametrader.recursos.deseo_sin_anuncios
import com.alejandro.gametrader.recursos.deseos_de
import com.alejandro.gametrader.recursos.deseos_vacio
import com.alejandro.gametrader.recursos.deseos_vacio_mios
import com.alejandro.gametrader.recursos.elegir_opcion
import com.alejandro.gametrader.recursos.filtro_plataforma
import com.alejandro.gametrader.recursos.filtro_tipo
import com.alejandro.gametrader.recursos.guardar
import com.alejandro.gametrader.recursos.mi_lista_deseos
import com.alejandro.gametrader.recursos.quitar_deseo_pregunta
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.CaratulaJuego
import com.alejandro.gametrader.ui.componentes.JuegoCatalogoElegido
import com.alejandro.gametrader.ui.componentes.ResultadosCatalogo
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.Chip
import com.alejandro.gametrader.ui.componentes.Desplegable
import com.alejandro.gametrader.ui.componentes.DialogoConfirmacion
import com.alejandro.gametrader.ui.componentes.ELEVACION_TARJETA
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.GrupoChips
import com.alejandro.gametrader.ui.componentes.nombrePlataforma
import com.alejandro.gametrader.ui.componentes.opcionesPlataformas
import com.alejandro.gametrader.ui.componentes.texto
import com.alejandro.gametrader.ui.pantallas.inicio.filaCompleta
import com.alejandro.gametrader.ui.pantallas.resenas.ANCHO_MINIMO_RESENA
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Lista de deseos de un usuario. Cada juego dice cuántos anuncios suyos hay a la venta, y al pulsar
// se abren esos anuncios. Si es mi lista, puedo añadir juegos y quitarlos
@Composable
fun PantallaDeseos(
    usuarioId: Long,
    nombre: String,
    alVolver: () -> Unit,
    alVerAnuncios: (Deseo) -> Unit,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "deseos-$usuarioId") {
        DeseosViewModel(usuarioId, contenedor.deseos, contenedor.anuncios, contenedor.sesion, contenedor.catalogo)
    }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val esMiLista = viewModel.esMiLista
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }
    val titulo = if (esMiLista) stringResource(Res.string.mi_lista_deseos) else stringResource(Res.string.deseos_de, nombre)

    Scaffold(
        topBar = { BarraSecundaria(titulo, alVolver) },
        floatingActionButton = {
            if (esMiLista) {
                val textoAnadir = stringResource(Res.string.boton_anadir_deseo)
                ExtendedFloatingActionButton(
                    onClick = viewModel::abrirFormulario,
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text(textoAnadir) },
                    modifier = Modifier.navigationBarsPadding().semantics { contentDescription = textoAnadir },
                )
            }
        },
    ) { margenes ->
        Box(Modifier.fillMaxSize().padding(margenes)) {
            when (val carga = estado.deseos) {
                EstadoCarga.Cargando -> EstadoCargando()
                is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::cargar)
                is EstadoCarga.Contenido -> if (carga.datos.isEmpty()) {
                    EstadoVacio(
                        icono = Icons.Outlined.Bookmarks,
                        titulo = titulo,
                        texto = stringResource(if (esMiLista) Res.string.deseos_vacio_mios else Res.string.deseos_vacio),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(ANCHO_MINIMO_RESENA),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        estado.errorAccion?.let { mensaje -> filaCompleta { Aviso(mensaje.texto(), esError = true) } }
                        items(carga.datos, key = { it.id }) { deseo ->
                            TarjetaDeseo(
                                deseo = deseo,
                                urlCaratula = deseo.juego?.let(viewModel.buscador::urlCaratula),
                                puedeQuitar = esMiLista,
                                alVerAnuncios = { alVerAnuncios(deseo) },
                                alQuitar = { viewModel.quitar(deseo) },
                            )
                        }
                    }
                }
            }
        }
    }

    estado.formulario?.let { formulario -> DialogoDeseo(formulario, estado.plataformas, viewModel) }
}

// Un juego de la lista: su carátula si está enlazado al catálogo, título, plataforma y un botón con los anuncios a
// la venta (si hay alguno)
@Composable
private fun TarjetaDeseo(deseo: Deseo, urlCaratula: String?, puedeQuitar: Boolean, alVerAnuncios: () -> Unit, alQuitar: () -> Unit) {
    var confirmar by rememberSaveable { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(ELEVACION_TARJETA),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                deseo.juego?.let { CaratulaJuego(urlCaratula, it.titulo, Modifier.padding(end = 12.dp).size(width = 42.dp, height = 56.dp)) }
                Column(Modifier.weight(1f)) {
                    Text(deseo.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        nombrePlataforma(deseo.plataforma) + " · " + stringResource(deseo.tipo.texto()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    condicionesDeseo(deseo)?.let { condiciones ->
                        Text(condiciones, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (puedeQuitar) {
                    IconButton(onClick = { confirmar = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.accion_quitar))
                    }
                }
            }
            if (deseo.anunciosDisponibles > 0) {
                val cantidad = deseo.anunciosDisponibles.toInt()
                FilledTonalButton(onClick = alVerAnuncios) {
                    Icon(Icons.Outlined.Sell, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(pluralStringResource(Res.plurals.deseo_a_la_venta, cantidad, cantidad), modifier = Modifier.padding(start = 8.dp))
                }
            } else {
                Text(stringResource(Res.string.deseo_sin_anuncios), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (confirmar) {
        DialogoConfirmacion(
            titulo = stringResource(Res.string.quitar_deseo_pregunta),
            texto = deseo.titulo,
            textoConfirmar = stringResource(Res.string.accion_quitar),
            alConfirmar = { confirmar = false; alQuitar() },
            alCancelar = { confirmar = false },
        )
    }
}

// Las condiciones de un deseo en una línea: "PAL · Al menos Completo · Hasta 30 €". Null si no tiene ninguna
@Composable
private fun condicionesDeseo(deseo: Deseo): String? = listOfNotNull(
    deseo.region?.let { stringResource(it.texto()) },
    deseo.completitudMinima?.let { stringResource(Res.string.deseo_al_menos, stringResource(it.texto())) },
    deseo.precioMaximo?.let { stringResource(Res.string.deseo_hasta, formatearImporte(it)) },
).takeIf { it.isNotEmpty() }?.joinToString(" · ")

// Formulario para añadir un juego a mi lista: título, tipo y plataforma, y las condiciones opcionales (región,
// completitud mínima y precio máximo)
@Composable
private fun DialogoDeseo(formulario: FormularioDeseo, plataformas: List<Plataforma>, viewModel: DeseosViewModel) {
    AlertDialog(
        onDismissRequest = viewModel::cerrarFormulario,
        title = { Text(stringResource(Res.string.anadir_deseo_titulo)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoTexto(formulario.titulo, viewModel::cambiarTitulo, stringResource(Res.string.campo_titulo), formulario.errorTitulo, maximo = Limites.TITULO)
                val resultadosCatalogo by viewModel.buscador.resultados.collectAsStateWithLifecycle()
                formulario.juego?.let { juego ->
                    JuegoCatalogoElegido(juego, viewModel.buscador, viewModel::quitarJuego)
                } ?: ResultadosCatalogo(resultadosCatalogo, viewModel.buscador::urlCaratula, viewModel::elegirJuego)
                GrupoChips(stringResource(Res.string.filtro_tipo)) {
                    TipoProducto.entries.forEach { tipo ->
                        Chip(stringResource(tipo.texto()), formulario.tipo == tipo) { viewModel.cambiarTipo(tipo) }
                    }
                }
                Desplegable(
                    etiqueta = stringResource(Res.string.filtro_plataforma),
                    opciones = opcionesPlataformas(plataformas),
                    seleccionado = formulario.plataformaId,
                    alElegir = { id -> id?.let(viewModel::cambiarPlataforma) },
                    error = formulario.errorPlataforma,
                    textoSinElegir = stringResource(Res.string.elegir_opcion),
                )
                Text(
                    stringResource(Res.string.deseo_condiciones),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                GrupoChips(stringResource(Res.string.campo_region)) {
                    RegionJuego.entries.forEach { region ->
                        Chip(stringResource(region.texto()), formulario.region == region) {
                            viewModel.cambiarRegion(region.takeIf { it != formulario.region })
                        }
                    }
                }
                GrupoChips(stringResource(Res.string.campo_completitud_minima)) {
                    Completitud.entries.forEach { completitud ->
                        Chip(stringResource(completitud.texto()), formulario.completitudMinima == completitud) {
                            viewModel.cambiarCompletitud(completitud.takeIf { it != formulario.completitudMinima })
                        }
                    }
                }
                CampoTexto(
                    formulario.precioMaximo,
                    viewModel::cambiarPrecioMaximo,
                    stringResource(Res.string.campo_precio_maximo),
                    formulario.errorPrecio,
                    tipoTeclado = KeyboardType.Decimal,
                    sufijo = "€",
                )
                formulario.error?.let { Aviso(it.texto(), esError = true) }
            }
        },
        confirmButton = {
            TextButton(onClick = viewModel::anadir, enabled = !formulario.enviando) {
                if (formulario.enviando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(stringResource(Res.string.guardar))
            }
        },
        dismissButton = {
            TextButton(onClick = viewModel::cerrarFormulario, enabled = !formulario.enviando) { Text(stringResource(Res.string.cancelar)) }
        },
    )
}
