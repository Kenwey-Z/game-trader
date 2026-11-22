package com.alejandro.gametrader.ui.pantallas.perfil

import com.alejandro.gametrader.ui.tema.relieveDeMenu
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.alejandro.gametrader.ui.componentes.SeparadorRelieve
import com.alejandro.gametrader.recursos.mis_reportes
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.Anuncio
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.amigos_titulo
import com.alejandro.gametrader.recursos.avisos_titulo
import com.alejandro.gametrader.recursos.mi_biblioteca
import com.alejandro.gametrader.recursos.mi_lista_deseos
import com.alejandro.gametrader.recursos.mis_anuncios
import com.alejandro.gametrader.recursos.mis_anuncios_vacio
import com.alejandro.gametrader.recursos.mis_resenas
import com.alejandro.gametrader.recursos.objetos_biblioteca
import com.alejandro.gametrader.recursos.perfil_ajustes
import com.alejandro.gametrader.recursos.perfil_cerrar_sesion
import com.alejandro.gametrader.recursos.perfil_cerrar_sesion_explicacion
import com.alejandro.gametrader.recursos.perfil_cerrar_sesion_pregunta
import com.alejandro.gametrader.recursos.perfil_editar
import com.alejandro.gametrader.recursos.perfil_sin_ciudad
import com.alejandro.gametrader.recursos.precio
import com.alejandro.gametrader.recursos.sin_valoraciones
import com.alejandro.gametrader.recursos.valoraciones
import com.alejandro.gametrader.ui.componentes.Avatar
import com.alejandro.gametrader.ui.componentes.Aviso
import com.alejandro.gametrader.ui.componentes.BloqueCargando
import com.alejandro.gametrader.ui.componentes.Contador
import com.alejandro.gametrader.ui.componentes.DialogoConfirmacion
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.FilaValoracion
import com.alejandro.gametrader.ui.componentes.FotoRemota
import com.alejandro.gametrader.ui.componentes.MenuAccionesAnuncio
import com.alejandro.gametrader.ui.componentes.NombreUsuario
import com.alejandro.gametrader.ui.componentes.ResumenValoracion
import com.alejandro.gametrader.ui.componentes.formatearImporte
import com.alejandro.gametrader.ui.componentes.texto
import com.alejandro.gametrader.ui.navegacion.espacioInferiorMenu
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Sección Perfil: mis datos, mi biblioteca, mis reseñas, mi lista de deseos, amigos, editar el perfil,
// ajustes, cerrar sesión y mis anuncios con su estado
@Composable
fun PantallaPerfil(
    alEditarPerfil: () -> Unit,
    alAbrirAjustes: () -> Unit,
    alAbrirAnuncio: (Long) -> Unit,
    alEditarAnuncio: (Long) -> Unit,
    alAbrirMiBiblioteca: () -> Unit,
    alAbrirAmigos: () -> Unit,
    alAbrirResenas: (usuarioId: Long, nombre: String) -> Unit,
    alAbrirDeseos: (usuarioId: Long, nombre: String) -> Unit,
    alAbrirPerfil: (usuarioId: Long) -> Unit,
    alAbrirAvisos: () -> Unit,
    alAbrirReportes: () -> Unit,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { PerfilViewModel(contenedor.sesion, contenedor.usuarios, contenedor.anuncios, contenedor.bibliotecas) }
    val usuario by viewModel.usuario.collectAsStateWithLifecycle()
    val misAnuncios by viewModel.misAnuncios.collectAsStateWithLifecycle()
    val errorAccion by viewModel.errorAccion.collectAsStateWithLifecycle()
    val miPerfilPublico by viewModel.miPerfilPublico.collectAsStateWithLifecycle()
    val misValoraciones by viewModel.misValoraciones.collectAsStateWithLifecycle()
    val avisos by contenedor.notificaciones.actuales.collectAsStateWithLifecycle()

    // Cada vez que se vuelve al perfil se recargan mis anuncios, por si se ha publicado o editado alguno
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargarAnuncios() }
    var confirmarCierre by rememberSaveable { mutableStateOf(false) }

    val margenSuperior = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = margenSuperior + 24.dp, bottom = espacioInferiorMenu()),
    ) {
        item {
            usuario?.let { datos ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Avatar(datos.nombre, datos.fotoUrl)
                    Column(Modifier.weight(1f)) {
                        Text(datos.nombre, style = MaterialTheme.typography.headlineMedium)
                        NombreUsuario(datos.nombreUsuario)
                        Text(
                            datos.ciudad ?: stringResource(Res.string.perfil_sin_ciudad),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            datos.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        miPerfilPublico?.let { ResumenValoracion(it.valoracionMedia, it.numeroValoraciones) }
                    }
                }
            }
            Spacer(Modifier.padding(12.dp))
            SeparadorRelieve()
        }
        item {
            OpcionPerfil(
                Icons.Outlined.CollectionsBookmark,
                stringResource(Res.string.mi_biblioteca),
                detalle = miPerfilPublico?.let { pluralStringResource(Res.plurals.objetos_biblioteca, it.objetosBiblioteca.toInt(), it.objetosBiblioteca.toInt()) },
                alPulsar = alAbrirMiBiblioteca,
            )
        }
        usuario?.let { yo ->
            item {
                OpcionPerfil(Icons.Outlined.RateReview, stringResource(Res.string.mis_resenas), miPerfilPublico?.numeroResenas?.toString()) {
                    alAbrirResenas(yo.id, yo.nombre)
                }
            }
            item {
                OpcionPerfil(Icons.Outlined.Bookmarks, stringResource(Res.string.mi_lista_deseos), miPerfilPublico?.numeroDeseos?.toString()) {
                    alAbrirDeseos(yo.id, yo.nombre)
                }
            }
        }
        item {
            OpcionPerfil(Icons.Outlined.Notifications, stringResource(Res.string.avisos_titulo), contador = avisos.avisosNoLeidos, alPulsar = alAbrirAvisos)
        }
        item {
            OpcionPerfil(Icons.Outlined.Group, stringResource(Res.string.amigos_titulo), contador = avisos.solicitudesAmistad, alPulsar = alAbrirAmigos)
        }
        item { OpcionPerfil(Icons.Outlined.Edit, stringResource(Res.string.perfil_editar), alPulsar = alEditarPerfil) }
        item { OpcionPerfil(Icons.Outlined.Flag, stringResource(Res.string.mis_reportes), alPulsar = alAbrirReportes) }
        item { OpcionPerfil(Icons.Outlined.Settings, stringResource(Res.string.perfil_ajustes), alPulsar = alAbrirAjustes) }
        item {
            OpcionPerfil(Icons.AutoMirrored.Outlined.Logout, stringResource(Res.string.perfil_cerrar_sesion)) {
                confirmarCierre = true
            }
        }

        item {
            SeparadorRelieve()
            Text(
                stringResource(Res.string.mis_anuncios),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
            )
            errorAccion?.let { Box(Modifier.padding(horizontal = 20.dp)) { Aviso(it.texto(), esError = true) } }
        }
        when (val carga = misAnuncios) {
            EstadoCarga.Cargando -> items(2) { BloqueCargando(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), altura = 72.dp) }
            is EstadoCarga.Error -> item { EstadoError(carga.mensaje, viewModel::cargarAnuncios, Modifier.height(260.dp)) }
            is EstadoCarga.Contenido -> if (carga.datos.isEmpty()) {
                item {
                    Text(
                        stringResource(Res.string.mis_anuncios_vacio),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            } else {
                items(carga.datos, key = { it.id }) { anuncio ->
                    FilaMiAnuncio(
                        anuncio = anuncio,
                        urlFoto = viewModel.urlFoto(anuncio),
                        alPulsar = { alAbrirAnuncio(anuncio.id) },
                        alEditar = { alEditarAnuncio(anuncio.id) },
                        alCambiarEstado = { viewModel.cambiarEstado(anuncio, it) },
                        alBorrar = { viewModel.borrar(anuncio) },
                    )
                }
            }
        }

        // Lo que opinan los demás de mi biblioteca, con sus comentarios (lo mismo que ven en mi perfil público)
        item {
            SeparadorRelieve(Modifier.padding(top = 16.dp))
            Text(
                stringResource(Res.string.valoraciones),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
            )
        }
        if (misValoraciones.isEmpty()) {
            item {
                Text(
                    stringResource(Res.string.sin_valoraciones),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        } else {
            items(misValoraciones, key = { "valoracion-${it.id}" }) { FilaValoracion(it, alAbrirPerfil) }
        }
    }

    if (confirmarCierre) {
        DialogoConfirmacion(
            titulo = stringResource(Res.string.perfil_cerrar_sesion_pregunta),
            texto = stringResource(Res.string.perfil_cerrar_sesion_explicacion),
            textoConfirmar = stringResource(Res.string.perfil_cerrar_sesion),
            alConfirmar = {
                confirmarCierre = false
                viewModel.cerrarSesion()
            },
            alCancelar = { confirmarCierre = false },
        )
    }
}


// Fila de una opción del perfil, con su icono y una flecha. El detalle (por ejemplo, cuántas reseñas hay)
// se ve a la derecha, antes de la flecha, igual que el punto con lo pendiente (por ejemplo, solicitudes de amistad).
// En relieve, como las secciones del menú: a ras del fondo, se levanta al pasar el ratón y se hunde al pulsarla
@Composable
fun OpcionPerfil(icono: ImageVector, texto: String, detalle: String? = null, contador: Long = 0, alPulsar: () -> Unit) {
    val interaccion = remember { MutableInteractionSource() }
    ListItem(
        headlineContent = { Text(texto) },
        leadingContent = { Icon(icono, contentDescription = null) },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                detalle?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Contador(contador)
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
            .padding(vertical = 4.dp)
            .relieveDeMenu(MaterialTheme.shapes.medium, interaccion, elegido = false)
            .clip(MaterialTheme.shapes.medium)
            .clickable(interactionSource = interaccion, indication = null, onClick = alPulsar),
    )
}

// Uno de mis anuncios: miniatura, título, precio y estado, con el menú de acciones del dueño
@Composable
private fun FilaMiAnuncio(
    anuncio: Anuncio,
    urlFoto: String?,
    alPulsar: () -> Unit,
    alEditar: () -> Unit,
    alCambiarEstado: (EstadoAnuncio) -> Unit,
    alBorrar: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = alPulsar)
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FotoRemota(urlFoto, anuncio.titulo, Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)))
        Column(Modifier.weight(1f)) {
            Text(anuncio.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(Res.string.precio, formatearImporte(anuncio.precio)),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                stringResource(anuncio.estado.texto()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        MenuAccionesAnuncio(anuncio, alEditar, alCambiarEstado, alBorrar)
    }
}
