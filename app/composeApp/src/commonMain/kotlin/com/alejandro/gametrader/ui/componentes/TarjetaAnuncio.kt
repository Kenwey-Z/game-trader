package com.alejandro.gametrader.ui.componentes

import com.alejandro.gametrader.modelo.RegionJuego
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.favorito_anadir
import com.alejandro.gametrader.recursos.favorito_bajo
import com.alejandro.gametrader.recursos.favorito_quitar
import com.alejandro.gametrader.recursos.favorito_subio
import com.alejandro.gametrader.recursos.precio
import com.alejandro.gametrader.recursos.sin_foto
import org.jetbrains.compose.resources.stringResource

// Tarjeta compacta de un anuncio, pensada para ir en cuadrícula (dos por fila en el móvil): la foto
// cuadrada es la protagonista y debajo van el precio, destacado, el título y los datos. Lleva las
// esquinas muy redondeadas y una sombra suave para separarse del fondo. Responde al tacto: se hunde un poco al
// pulsarla y, en el ordenador, se levanta y acerca la foto al pasar el ratón. Su foto "vuela" al detalle al abrirlo
@Composable
fun TarjetaAnuncio(
    titulo: String,
    plataforma: String,
    precio: Double,
    conservacion: EstadoConservacion,
    incluyeCaja: Boolean,
    incluyeManual: Boolean,
    urlFoto: String?,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    estado: EstadoAnuncio = EstadoAnuncio.DISPONIBLE,
    esFavorito: Boolean? = null,
    alPulsarFavorito: () -> Unit = {},
    // En favoritos: el precio de antes si ha cambiado, para enseñar de cuánto a cuánto ha bajado o subido
    precioAnterior: Double? = null,
    // Para que la foto vuele al detalle del anuncio al abrirlo
    anuncioId: Long? = null,
    // Ficha retro: la región, si se conoce
    region: RegionJuego? = null,
) {
    if (anuncioId != null) FotosVistas.guardar(anuncioId, urlFoto)
    val interaccion = remember { MutableInteractionSource() }
    val encima by interaccion.collectIsHoveredAsState()
    val zoomFoto by animateFloatAsState(if (encima) ZOOM_FOTO_ENCIMA else 1f, tween(DURACION_TRANSICION))
    Card(
        onClick = alPulsar,
        modifier = modifier.fillMaxWidth().respuestaAlPulsar(interaccion),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(
            defaultElevation = ELEVACION_TARJETA,
            pressedElevation = 1.dp,
            hoveredElevation = ELEVACION_TARJETA_ENCIMA,
        ),
        interactionSource = interaccion,
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).padding(6.dp).fotoCompartida(anuncioId).clip(MaterialTheme.shapes.medium)) {
            FotoRemota(
                url = urlFoto,
                descripcion = titulo,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = zoomFoto
                    scaleY = zoomFoto
                },
            )

            // Si el anuncio no está disponible, una etiqueta sobre la foto lo dice
            if (estado != EstadoAnuncio.DISPONIBLE) {
                EtiquetaEstado(estado, Modifier.align(Alignment.TopStart).padding(8.dp))
            }
            if (esFavorito != null) {
                BotonFavorito(
                    esFavorito = esFavorito,
                    alPulsar = alPulsarFavorito,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp)) {
            Text(
                text = stringResource(Res.string.precio, formatearImporte(precio)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            if (precioAnterior != null && precioAnterior != precio) {
                val bajo = precio < precioAnterior
                Text(
                    text = stringResource(
                        if (bajo) Res.string.favorito_bajo else Res.string.favorito_subio,
                        formatearImporte(precioAnterior),
                        formatearImporte(precio),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    // Una bajada es buena noticia para quien lo tiene en favoritos: se resalta
                    color = if (bajo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (bajo) FontWeight.Bold else FontWeight.Normal,
                )
            }
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = nombrePlataforma(plataforma) + " · " + stringResource(conservacion.texto()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = textoFichaRetro(conservacion, incluyeCaja, incluyeManual, region),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// Etiqueta con el estado del anuncio (reservado, vendido o retirado)
@Composable
fun EtiquetaEstado(estado: EstadoAnuncio, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(estado.texto()).uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

// Corazón para marcar o desmarcar un favorito. Lleva un fondo para verse bien sobre cualquier foto, y late al
// marcarlo o desmarcarlo (no al aparecer la tarjeta)
@Composable
fun BotonFavorito(esFavorito: Boolean, alPulsar: () -> Unit, modifier: Modifier = Modifier) {
    val latido = remember { Animatable(1f) }
    val anterior = remember { mutableListOf(esFavorito) }
    LaunchedEffect(esFavorito) {
        if (anterior[0] == esFavorito) return@LaunchedEffect
        anterior[0] = esFavorito
        latido.animateTo(1.35f, tween(110))
        latido.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }
    IconButton(onClick = alPulsar, modifier = modifier) {
        Box(
            Modifier
                .graphicsLayer {
                    scaleX = latido.value
                    scaleY = latido.value
                }
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (esFavorito) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(if (esFavorito) Res.string.favorito_quitar else Res.string.favorito_anadir),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

// Marcador neutro, con un icono de mando, para los anuncios que no tienen fotos
@Composable
fun FotoSinImagen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.SportsEsports,
            contentDescription = stringResource(Res.string.sin_foto),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
    }
}

// Tarjeta vacía que late mientras carga el catálogo, con la misma forma que una tarjeta real
@Composable
fun TarjetaCargando(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = ELEVACION_TARJETA),
    ) {
        BloqueCargando(Modifier.fillMaxWidth().aspectRatio(1f).padding(6.dp))
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp)) {
            BloqueCargando(Modifier.fillMaxWidth(0.4f), altura = 20.dp)
            Spacer(Modifier.height(6.dp))
            BloqueCargando(Modifier.fillMaxWidth(0.9f))
            Spacer(Modifier.height(6.dp))
            BloqueCargando(Modifier.fillMaxWidth(0.6f))
        }
    }
}

// Sombra de las tarjetas: suave, solo para que se separen del fondo
val ELEVACION_TARJETA = 3.dp

// Al pasar el ratón, la tarjeta se levanta un poco más y la foto se acerca
private val ELEVACION_TARJETA_ENCIMA = 8.dp
private const val ZOOM_FOTO_ENCIMA = 1.06f
