package com.alejandro.gametrader.ui.pantallas.avisos

import com.alejandro.gametrader.ui.componentes.SeparadorRelieve
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.modelo.Aviso
import com.alejandro.gametrader.modelo.TipoAviso
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.aviso_anuncio_borrado
import com.alejandro.gametrader.recursos.aviso_anuncio_retirado
import com.alejandro.gametrader.recursos.aviso_caratula_aprobada
import com.alejandro.gametrader.recursos.aviso_caratula_rechazada
import com.alejandro.gametrader.recursos.aviso_caratula_ya_tiene
import com.alejandro.gametrader.recursos.aviso_deseo_en_venta
import com.alejandro.gametrader.recursos.aviso_deseo_en_biblioteca
import com.alejandro.gametrader.recursos.aviso_favorito_bajo
import com.alejandro.gametrader.recursos.aviso_favorito_subio
import com.alejandro.gametrader.recursos.aviso_favorito_texto
import com.alejandro.gametrader.recursos.aviso_reporte_descartado
import com.alejandro.gametrader.recursos.aviso_reporte_resuelto
import com.alejandro.gametrader.recursos.aviso_reserva_cancelada
import com.alejandro.gametrader.recursos.aviso_respuesta_soporte
import com.alejandro.gametrader.recursos.aviso_sin_publicar
import com.alejandro.gametrader.recursos.aviso_sin_publicar_hasta
import com.alejandro.gametrader.recursos.avisos_titulo
import com.alejandro.gametrader.recursos.avisos_vacio
import com.alejandro.gametrader.recursos.avisos_vacio_texto
import com.alejandro.gametrader.recursos.sancion_motivo
import com.alejandro.gametrader.ui.componentes.BarraSecundaria
import com.alejandro.gametrader.ui.componentes.EstadoCarga
import com.alejandro.gametrader.ui.componentes.EstadoCargando
import com.alejandro.gametrader.ui.componentes.EstadoError
import com.alejandro.gametrader.ui.componentes.EstadoVacio
import com.alejandro.gametrader.ui.componentes.formatearFecha
import com.alejandro.gametrader.ui.componentes.formatearHora
import com.alejandro.gametrader.ui.componentes.formatearImporte
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

// Lista de avisos: reservas que me han cancelado, anuncios nuevos de mi lista de deseos, reportes míos ya cerrados
// (con la respuesta del soporte) y lo que ha hecho el administrador con mis anuncios o mi cuenta (con el motivo), el
// más reciente arriba. Al tocar uno se abre el anuncio del que habla, "Mis reportes" o la biblioteca de quien tiene algo
// de mi lista de deseos
@Composable
fun PantallaAvisos(
    alVolver: () -> Unit,
    alAbrirAnuncio: (Long) -> Unit,
    alAbrirReportes: () -> Unit,
    alAbrirBiblioteca: (usuarioId: Long, nombre: String) -> Unit,
) {
    val contenedor = LocalContenedor.current
    val viewModel = viewModel { AvisosViewModel(contenedor.avisos, contenedor.notificaciones) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }

    Scaffold(topBar = { BarraSecundaria(stringResource(Res.string.avisos_titulo), alVolver) }) { margenes ->
        when (val carga = estado) {
            EstadoCarga.Cargando -> EstadoCargando(Modifier.padding(margenes))
            is EstadoCarga.Error -> EstadoError(carga.mensaje, viewModel::cargar, Modifier.padding(margenes))
            is EstadoCarga.Contenido -> if (carga.datos.isEmpty()) {
                EstadoVacio(
                    icono = Icons.Outlined.NotificationsNone,
                    titulo = stringResource(Res.string.avisos_vacio),
                    texto = stringResource(Res.string.avisos_vacio_texto),
                    modifier = Modifier.padding(margenes),
                )
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(margenes), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(carga.datos, key = { it.id }) { aviso ->
                        // Los de un anuncio abren el anuncio, y los de un reporte, "Mis reportes"
                        val alPulsar = when {
                            aviso.tipo.esDeReporte() -> alAbrirReportes
                            aviso.anuncioId != null -> { { alAbrirAnuncio(aviso.anuncioId) } }
                            aviso.tipo == TipoAviso.DESEO_EN_BIBLIOTECA ->
                                duenoDeBiblioteca(aviso)?.let { (id, nombre) -> { alAbrirBiblioteca(id, nombre) } }
                            else -> null
                        }
                        FilaAviso(aviso, alPulsar)
                        SeparadorRelieve()
                    }
                }
            }
        }
    }
}

// Un aviso: icono según el tipo, el texto, el detalle (el motivo de la cancelación) y la fecha. Los nuevos, en negrita
@Composable
private fun FilaAviso(aviso: Aviso, alPulsar: (() -> Unit)?) {
    val texto = when (aviso.tipo) {
        TipoAviso.RESERVA_CANCELADA -> stringResource(Res.string.aviso_reserva_cancelada, aviso.titulo)
        TipoAviso.DESEO_EN_VENTA ->
            stringResource(Res.string.aviso_deseo_en_venta, aviso.titulo, formatearImporte(aviso.detalle?.toDoubleOrNull() ?: 0.0))
        TipoAviso.REPORTE_RESUELTO -> stringResource(Res.string.aviso_reporte_resuelto, aviso.titulo)
        TipoAviso.REPORTE_DESCARTADO -> stringResource(Res.string.aviso_reporte_descartado, aviso.titulo)
        TipoAviso.ANUNCIO_RETIRADO -> stringResource(Res.string.aviso_anuncio_retirado, aviso.titulo)
        TipoAviso.ANUNCIO_BORRADO -> stringResource(Res.string.aviso_anuncio_borrado, aviso.titulo)
        // En este aviso el "título" es hasta cuándo dura (vacío: sin fecha)
        TipoAviso.SIN_PUBLICAR -> aviso.titulo.takeIf { it.isNotBlank() }?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
            ?.let { stringResource(Res.string.aviso_sin_publicar_hasta, formatearFecha(it), formatearHora(it)) }
            ?: stringResource(Res.string.aviso_sin_publicar)
        TipoAviso.PRECIO_FAVORITO -> {
            val precios = preciosDeFavorito(aviso)
            val bajo = precios != null && precios.second < precios.first
            stringResource(if (bajo) Res.string.aviso_favorito_bajo else Res.string.aviso_favorito_subio, aviso.titulo)
        }
        TipoAviso.CARATULA_APROBADA -> stringResource(Res.string.aviso_caratula_aprobada, aviso.titulo)
        TipoAviso.CARATULA_RECHAZADA -> stringResource(Res.string.aviso_caratula_rechazada, aviso.titulo)
        TipoAviso.DESEO_EN_BIBLIOTECA ->
            stringResource(Res.string.aviso_deseo_en_biblioteca, duenoDeBiblioteca(aviso)?.second.orEmpty(), aviso.titulo)
    }
    // Lo que acompaña al aviso: la respuesta del soporte, o el motivo de la sanción
    val explicacion = aviso.detalle?.let {
        when (aviso.tipo) {
            TipoAviso.REPORTE_RESUELTO, TipoAviso.REPORTE_DESCARTADO -> stringResource(Res.string.aviso_respuesta_soporte, it)
            TipoAviso.ANUNCIO_RETIRADO, TipoAviso.ANUNCIO_BORRADO, TipoAviso.SIN_PUBLICAR -> stringResource(Res.string.sancion_motivo, it)
            TipoAviso.PRECIO_FAVORITO -> preciosDeFavorito(aviso)?.let { (antes, ahora) ->
                stringResource(Res.string.aviso_favorito_texto, formatearImporte(antes), formatearImporte(ahora))
            }
            // El rechazo automático (otra portada aprobada antes) llega como una marca, y se enseña en el idioma de la app
            TipoAviso.CARATULA_RECHAZADA ->
                if (it == MOTIVO_YA_TIENE_CARATULA) stringResource(Res.string.aviso_caratula_ya_tiene) else stringResource(Res.string.sancion_motivo, it)
            else -> null
        }
    }
    Row(
        Modifier.fillMaxWidth().then(if (alPulsar != null) Modifier.clickable(onClick = alPulsar) else Modifier)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            when (aviso.tipo) {
                TipoAviso.RESERVA_CANCELADA -> Icons.Outlined.EventBusy
                TipoAviso.DESEO_EN_VENTA -> Icons.Outlined.Sell
                TipoAviso.REPORTE_RESUELTO, TipoAviso.REPORTE_DESCARTADO -> Icons.Outlined.Flag
                TipoAviso.ANUNCIO_RETIRADO, TipoAviso.ANUNCIO_BORRADO, TipoAviso.SIN_PUBLICAR -> Icons.Outlined.Gavel
                TipoAviso.PRECIO_FAVORITO -> Icons.Outlined.FavoriteBorder
                TipoAviso.CARATULA_APROBADA, TipoAviso.CARATULA_RECHAZADA -> Icons.Outlined.Image
                TipoAviso.DESEO_EN_BIBLIOTECA -> Icons.Outlined.CollectionsBookmark
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(texto, style = MaterialTheme.typography.bodyLarge, fontWeight = if (aviso.leido) FontWeight.Normal else FontWeight.Bold)
            if (aviso.tipo == TipoAviso.RESERVA_CANCELADA) {
                aviso.detalle?.let { Text("«$it»", style = MaterialTheme.typography.bodyMedium) }
            }
            explicacion?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text(formatearFecha(aviso.fecha), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// Motivo con el que la app de gestión rechaza sola una portada cuando el juego ya tiene otra (PortadaDAO.MOTIVO_YA_TIENE)
const val MOTIVO_YA_TIENE_CARATULA = "ya_tiene_caratula"

// En el aviso de un favorito que cambia de precio, el detalle trae el precio de antes y el de ahora: "50.00;45.00".
// Null si no se puede leer
fun preciosDeFavorito(aviso: Aviso): Pair<Double, Double>? {
    val partes = aviso.detalle?.split(";") ?: return null
    val antes = partes.getOrNull(0)?.toDoubleOrNull() ?: return null
    val ahora = partes.getOrNull(1)?.toDoubleOrNull() ?: return null
    return antes to ahora
}

// En el aviso de un deseo que alguien tiene en su biblioteca, el detalle trae el id y el nombre del dueño: "3;Marcos".
// Null si no se puede leer
fun duenoDeBiblioteca(aviso: Aviso): Pair<Long, String>? {
    val partes = aviso.detalle?.split(";", limit = 2) ?: return null
    val id = partes.getOrNull(0)?.toLongOrNull() ?: return null
    return id to partes.getOrNull(1).orEmpty()
}

// Avisos de un reporte mío que el administrador ha cerrado
private fun TipoAviso.esDeReporte() = this == TipoAviso.REPORTE_RESUELTO || this == TipoAviso.REPORTE_DESCARTADO
