package com.alejandro.gametrader.ui.pantallas.resenas

import com.alejandro.gametrader.ui.componentes.BotonRedondoRelieve
import com.alejandro.gametrader.ui.componentes.DialogoRelieve
import com.alejandro.gametrader.ui.componentes.BotonTextoRelieve
import com.alejandro.gametrader.ui.componentes.BotonFlotanteRelieve
import com.alejandro.gametrader.ui.componentes.ResultadosCatalogo
import com.alejandro.gametrader.ui.componentes.JuegoCatalogoElegido
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.modelo.Resena
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.accion_borrar
import com.alejandro.gametrader.recursos.accion_editar
import com.alejandro.gametrader.recursos.borrar_resena_explicacion
import com.alejandro.gametrader.recursos.borrar_resena_pregunta
import com.alejandro.gametrader.recursos.boton_resenar
import com.alejandro.gametrader.recursos.campo_opcional
import com.alejandro.gametrader.recursos.campo_texto_resena
import com.alejandro.gametrader.recursos.campo_titulo
import com.alejandro.gametrader.recursos.cancelar
import com.alejandro.gametrader.recursos.elegir_media_estrellas
import com.alejandro.gametrader.recursos.elegir_opcion
import com.alejandro.gametrader.recursos.filtro_plataforma
import com.alejandro.gametrader.recursos.guardar
import com.alejandro.gametrader.recursos.mas_opciones
import com.alejandro.gametrader.recursos.mis_resenas
import com.alejandro.gametrader.recursos.resena_cambiar
import com.alejandro.gametrader.recursos.resena_explicacion
import com.alejandro.gametrader.recursos.resena_nueva
import com.alejandro.gametrader.recursos.resenas_de
import com.alejandro.gametrader.recursos.resenas_vacio
import com.alejandro.gametrader.recursos.resenas_vacio_mias
import com.alejandro.gametrader.recursos.tu_puntuacion
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.CampoTexto
import com.alejandro.gametrader.ui.componentes.Desplegable
import com.alejandro.gametrader.ui.componentes.DialogoConfirmacion
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.SelectorEstrellas
import com.alejandro.gametrader.ui.componentes.TarjetaResena
import com.alejandro.gametrader.ui.componentes.formatearEstrellas
import com.alejandro.gametrader.ui.componentes.nombrePlataforma
import com.alejandro.gametrader.ui.componentes.opcionesPlataformas
import com.alejandro.gametrader.ui.componentes.texto
import com.alejandro.gametrader.ui.pantallas.inicio.filaCompleta
import org.jetbrains.compose.resources.stringResource

// Ancho mínimo de una reseña: una columna en el móvil y dos o más en una tablet o en horizontal
val ANCHO_MINIMO_RESENA = 320.dp

// Reseñas de un usuario, la más reciente primero. Si son las mías, puedo escribir una nueva y cambiar
// o borrar las que ya tengo desde el menú de cada una
@Composable
fun PantallaResenas(usuarioId: Long, nombre: String, alVolver: () -> Unit, alAbrirComentarios: (Long) -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "resenas-$usuarioId") {
        ResenasViewModel(usuarioId, contenedor.resenas, contenedor.anuncios, contenedor.sesion, contenedor.catalogo)
    }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val sonMias = viewModel.sonMias
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }

    Scaffold(
        topBar = {
            BarraSecundaria(if (sonMias) stringResource(Res.string.mis_resenas) else stringResource(Res.string.resenas_de, nombre), alVolver)
        },
        floatingActionButton = {
            if (sonMias) {
                val textoResenar = stringResource(Res.string.boton_resenar)
                BotonFlotanteRelieve(
                    onClick = viewModel::nuevaResena,
                    icon = { Icon(Icons.Outlined.RateReview, contentDescription = null) },
                    text = { Text(textoResenar) },
                    modifier = Modifier.navigationBarsPadding().semantics { contentDescription = textoResenar },
                )
            }
        },
    ) { margenes ->
        Box(Modifier.fillMaxSize().padding(margenes)) {
            when (val carga = estado.resenas) {
                EstadoCarga.Cargando -> EstadoCargando()
                is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::cargar)
                is EstadoCarga.Contenido -> if (carga.datos.isEmpty()) {
                    EstadoVacio(
                        icono = Icons.Outlined.RateReview,
                        titulo = if (sonMias) stringResource(Res.string.mis_resenas) else stringResource(Res.string.resenas_de, nombre),
                        texto = stringResource(if (sonMias) Res.string.resenas_vacio_mias else Res.string.resenas_vacio),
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
                        items(carga.datos, key = { it.id }) { resena ->
                            TarjetaResena(
                                resena = resena,
                                alPulsarMeGusta = { viewModel.alternarMeGusta(resena) },
                                alAbrirComentarios = { alAbrirComentarios(resena.id) },
                                menu = {
                                    if (sonMias) {
                                        MenuResena(
                                            alCambiar = { viewModel.cambiarResena(resena) },
                                            alBorrar = { viewModel.borrar(resena) },
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    estado.formulario?.let { formulario ->
        DialogoResena(
            formulario = formulario,
            plataformas = estado.plataformas,
            viewModel = viewModel,
        )
    }
}

// Menú "⋮" de una reseña mía. Borrarla pide confirmación
@Composable
private fun MenuResena(alCambiar: () -> Unit, alBorrar: () -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    var confirmar by rememberSaveable { mutableStateOf(false) }
    Box {
        BotonRedondoRelieve(onClick = { abierto = true }) {
            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(Res.string.mas_opciones))
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }, shape = MaterialTheme.shapes.large, containerColor = MaterialTheme.colorScheme.background) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.accion_editar)) },
                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                onClick = { abierto = false; alCambiar() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.accion_borrar)) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                onClick = { abierto = false; confirmar = true },
            )
        }
    }
    if (confirmar) {
        DialogoConfirmacion(
            titulo = stringResource(Res.string.borrar_resena_pregunta),
            texto = stringResource(Res.string.borrar_resena_explicacion),
            textoConfirmar = stringResource(Res.string.accion_borrar),
            alConfirmar = { confirmar = false; alBorrar() },
            alCancelar = { confirmar = false },
        )
    }
}

// Formulario de una reseña: el juego (título y plataforma), las estrellas y el texto. Si se está
// cambiando una reseña, el juego se enseña pero no se puede cambiar
@Composable
internal fun DialogoResena(formulario: FormularioResena, plataformas: List<Plataforma>, viewModel: ResenasViewModel) {
    val nueva = formulario.id == null
    DialogoRelieve(
        onDismissRequest = viewModel::cerrarFormulario,
        title = { Text(stringResource(if (nueva) Res.string.resena_nueva else Res.string.resena_cambiar)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (nueva) {
                    Text(stringResource(Res.string.resena_explicacion), style = MaterialTheme.typography.bodyMedium)
                    CampoTexto(formulario.titulo, viewModel::cambiarTitulo, stringResource(Res.string.campo_titulo), formulario.errorTitulo, maximo = Limites.TITULO)
                    // El juego del catálogo elegido (con su carátula, o la opción de subir una), o los que coinciden con lo escrito
                    val resultadosCatalogo by viewModel.buscador.resultados.collectAsStateWithLifecycle()
                    formulario.juego?.let { juego ->
                        JuegoCatalogoElegido(juego, viewModel.buscador, viewModel::quitarJuego)
                    } ?: ResultadosCatalogo(resultadosCatalogo, viewModel.buscador::urlCaratula, viewModel::elegirJuego)
                    Desplegable(
                        etiqueta = stringResource(Res.string.filtro_plataforma),
                        opciones = opcionesPlataformas(plataformas),
                        seleccionado = formulario.plataformaId,
                        alElegir = { id -> id?.let(viewModel::cambiarPlataforma) },
                        error = formulario.errorPlataforma,
                        textoSinElegir = stringResource(Res.string.elegir_opcion),
                    )
                } else {
                    Text(formulario.titulo, style = MaterialTheme.typography.titleMedium)
                    Text(nombrePlataforma(formulario.plataforma), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    stringResource(Res.string.tu_puntuacion) + if (formulario.puntuacion > 0) " · " + formatearEstrellas(formulario.puntuacion) else "",
                    style = MaterialTheme.typography.titleSmall,
                )
                SelectorEstrellas(formulario.puntuacion, viewModel::cambiarPuntuacion)
                if (formulario.sinPuntuacion) {
                    Text(stringResource(Res.string.elegir_media_estrellas), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                CampoTexto(
                    valor = formulario.texto,
                    alCambiar = viewModel::cambiarTexto,
                    etiqueta = stringResource(Res.string.campo_opcional, stringResource(Res.string.campo_texto_resena)),
                    maximo = Limites.RESENA,
                    error = formulario.errorTexto,
                    unaLinea = false,
                    lineasMinimas = 3,
                    accionTeclado = ImeAction.Default,
                )
                formulario.error?.let { Aviso(it.texto(), esError = true) }
            }
        },
        confirmButton = {
            BotonTextoRelieve(onClick = viewModel::guardar, enabled = !formulario.enviando) {
                if (formulario.enviando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(stringResource(Res.string.guardar))
            }
        },
        dismissButton = {
            BotonTextoRelieve(onClick = viewModel::cerrarFormulario, enabled = !formulario.enviando) { Text(stringResource(Res.string.cancelar)) }
        },
    )
}
