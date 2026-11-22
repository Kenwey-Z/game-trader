package com.alejandro.gametrader.ui.pantallas.resenas

import com.alejandro.gametrader.ui.componentes.BotonRedondoRelieve
import com.alejandro.gametrader.ui.componentes.SeparadorRelieve
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.ComentarioResena
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.accion_borrar
import com.alejandro.gametrader.recursos.borrar_comentario
import com.alejandro.gametrader.recursos.borrar_comentario_pregunta
import com.alejandro.gametrader.recursos.comentarios_titulo
import com.alejandro.gametrader.recursos.enviar_comentario
import com.alejandro.gametrader.recursos.escribe_comentario
import com.alejandro.gametrader.recursos.sin_comentarios
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.CampoEscribir
import com.alejandro.gametrader.ui.componentes.DialogoConfirmacion
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.TarjetaResena
import com.alejandro.gametrader.ui.componentes.formatearFecha
import com.alejandro.gametrader.ui.componentes.texto
import org.jetbrains.compose.resources.stringResource

// Comentarios de una reseña: arriba la reseña (con su "me gusta"), debajo los comentarios y abajo del todo
// el campo para escribir uno. El nombre de cada autor abre su perfil
@Composable
fun PantallaComentarios(resenaId: Long, alVolver: () -> Unit, alAbrirPerfil: (Long) -> Unit) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel(key = "comentarios-$resenaId") {
        ComentariosViewModel(resenaId, contenedor.resenas, contenedor.sesion)
    }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Scaffold(topBar = { BarraSecundaria(stringResource(Res.string.comentarios_titulo), alVolver) }) { margenes ->
        Column(Modifier.fillMaxSize().padding(margenes).imePadding()) {
            Box(Modifier.weight(1f)) {
                when (val carga = estado.datos) {
                    EstadoCarga.Cargando -> EstadoCargando()
                    is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::cargar)
                    is EstadoCarga.Contenido -> LazyColumn(contentPadding = PaddingValues(16.dp)) {
                        item {
                            TarjetaResena(
                                resena = carga.datos.resena,
                                alPulsarAutor = { alAbrirPerfil(carga.datos.resena.autor.id) },
                                alPulsarMeGusta = viewModel::alternarMeGusta,
                            )
                        }
                        estado.errorAccion?.let { mensaje -> item { Box(Modifier.padding(top = 12.dp)) { Aviso(mensaje.texto(), esError = true) } } }
                        if (carga.datos.comentarios.isEmpty()) {
                            item {
                                Text(
                                    stringResource(Res.string.sin_comentarios),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 24.dp),
                                )
                            }
                        }
                        items(carga.datos.comentarios, key = { it.id }) { comentario ->
                            FilaComentario(
                                comentario = comentario,
                                puedeBorrar = viewModel.puedeBorrar(comentario),
                                alPulsarAutor = { alAbrirPerfil(comentario.autor.id) },
                                alBorrar = { viewModel.borrar(comentario) },
                            )
                        }
                    }
                }
            }
            if (estado.datos is EstadoCarga.Contenido) {
                CampoEscribir(
                    texto = estado.texto,
                    textoVacio = stringResource(Res.string.escribe_comentario),
                    descripcionEnviar = stringResource(Res.string.enviar_comentario),
                    enviando = estado.enviando,
                    error = estado.errorTexto?.let { stringResource(it.texto()) },
                    alCambiar = viewModel::cambiarTexto,
                    alEnviar = viewModel::enviar,
                    maximo = Limites.COMENTARIO_RESENA,
                )
            }
        }
    }
}

// Un comentario: autor, fecha y texto. Borrarlo pide confirmación
@Composable
private fun FilaComentario(comentario: ComentarioResena, puedeBorrar: Boolean, alPulsarAutor: () -> Unit, alBorrar: () -> Unit) {
    var confirmar by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    comentario.autor.nombre + " · " + formatearFecha(comentario.fecha),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = alPulsarAutor),
                )
                Text(comentario.texto, style = MaterialTheme.typography.bodyMedium)
            }
            if (puedeBorrar) {
                BotonRedondoRelieve(onClick = { confirmar = true }) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.borrar_comentario))
                }
            }
        }
        SeparadorRelieve(Modifier.padding(top = 12.dp))
    }
    if (confirmar) {
        DialogoConfirmacion(
            titulo = stringResource(Res.string.borrar_comentario_pregunta),
            texto = comentario.texto,
            textoConfirmar = stringResource(Res.string.accion_borrar),
            alConfirmar = { confirmar = false; alBorrar() },
            alCancelar = { confirmar = false },
        )
    }
}
