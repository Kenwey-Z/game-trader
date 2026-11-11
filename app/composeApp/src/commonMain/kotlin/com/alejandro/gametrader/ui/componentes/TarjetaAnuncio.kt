package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.favorito_anadir
import com.alejandro.gametrader.recursos.favorito_quitar
import com.alejandro.gametrader.recursos.precio
import com.alejandro.gametrader.recursos.sin_foto
import org.jetbrains.compose.resources.stringResource

// Tarjeta de un anuncio: la foto, grande, es la protagonista; debajo van los datos y el precio destacado.
// Se usa en el catálogo, en favoritos y en mis anuncios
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
) {
    Card(
        onClick = alPulsar,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 3f)) {
            FotoRemota(url = urlFoto, descripcion = titulo, modifier = Modifier.fillMaxSize())

            // Si el anuncio no está disponible, una etiqueta sobre la foto lo dice
            if (estado != EstadoAnuncio.DISPONIBLE) {
                EtiquetaEstado(estado, Modifier.align(Alignment.TopStart).padding(12.dp))
            }
            if (esFavorito != null) {
                BotonFavorito(
                    esFavorito = esFavorito,
                    alPulsar = alPulsarFavorito,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                )
            }
        }
        Column(Modifier.padding(16.dp)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = nombrePlataforma(plataforma),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(conservacion.texto()),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = stringResource(textoCajaManual(incluyeCaja, incluyeManual)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(Res.string.precio, formatearImporte(precio)),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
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
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

// Corazón para marcar o desmarcar un favorito. Lleva un fondo para verse bien sobre cualquier foto
@Composable
fun BotonFavorito(esFavorito: Boolean, alPulsar: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = alPulsar, modifier = modifier) {
        Box(
            Modifier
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        BloqueCargando(Modifier.fillMaxWidth().aspectRatio(4f / 3f))
        Column(Modifier.padding(16.dp)) {
            BloqueCargando(Modifier.fillMaxWidth(0.8f), altura = 22.dp)
            Spacer(Modifier.height(8.dp))
            BloqueCargando(Modifier.fillMaxWidth(0.4f))
            Spacer(Modifier.height(16.dp))
            BloqueCargando(Modifier.fillMaxWidth(0.3f))
        }
    }
}
