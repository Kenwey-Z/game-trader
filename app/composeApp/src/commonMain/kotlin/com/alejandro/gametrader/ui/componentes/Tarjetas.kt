package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.foto_perfil
import com.alejandro.gametrader.recursos.precio
import com.alejandro.gametrader.ui.pantallas.perfil.Inicial
import com.alejandro.gametrader.ui.tema.bordeCristal
import org.jetbrains.compose.resources.stringResource

private val FORMA_TARJETA = RoundedCornerShape(16.dp)

// Tarjeta compacta del catálogo, al estilo de las apps de segunda mano: foto cuadrada grande, el precio
// destacado justo debajo, el título y, en pequeño, la plataforma y la ciudad. Pensada para ir de dos en dos
@Composable
fun TarjetaCompacta(
    titulo: String,
    precio: Double,
    detalle: String,
    urlFoto: String?,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    estado: EstadoAnuncio = EstadoAnuncio.DISPONIBLE,
    esFavorito: Boolean? = null,
    alPulsarFavorito: () -> Unit = {},
) {
    Card(
        onClick = alPulsar,
        shape = FORMA_TARJETA,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier.fillMaxWidth().bordeCristal(FORMA_TARJETA),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            FotoRemota(url = urlFoto, descripcion = titulo, modifier = Modifier.fillMaxSize())
            if (estado != EstadoAnuncio.DISPONIBLE) {
                EtiquetaEstado(estado, Modifier.align(Alignment.TopStart).padding(8.dp))
            }
            if (esFavorito != null) {
                BotonFavorito(esFavorito, alPulsarFavorito, Modifier.align(Alignment.TopEnd))
            }
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(Res.string.precio, formatearImporte(precio)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(titulo, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                detalle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// Portada vertical, como las de una biblioteca de juegos: la foto ocupa toda la tarjeta y el título va
// encima, sobre un degradado oscuro para que se lea con cualquier foto
@Composable
fun TarjetaPortada(
    titulo: String,
    subtitulo: String,
    urlFoto: String?,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = alPulsar,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = modifier.aspectRatio(3f / 4f).bordeCristal(RoundedCornerShape(12.dp)),
    ) {
        Box(Modifier.fillMaxSize()) {
            FotoRemota(url = urlFoto, descripcion = titulo, modifier = Modifier.fillMaxSize())
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                    .padding(start = 10.dp, end = 10.dp, top = 28.dp, bottom = 10.dp),
            ) {
                Text(
                    titulo,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(subtitulo, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f), maxLines = 1)
            }
        }
    }
}

// Foto de perfil redonda. Si el usuario no tiene foto, se ve la inicial de su nombre
@Composable
fun FotoPerfil(url: String?, nombre: String, modifier: Modifier = Modifier, tamano: Dp = 64.dp) {
    if (url == null) {
        Inicial(nombre, modifier.size(tamano))
    } else {
        AsyncImage(
            model = url,
            contentDescription = stringResource(Res.string.foto_perfil, nombre),
            contentScale = ContentScale.Crop,
            modifier = modifier.size(tamano).clip(CircleShape).bordeCristal(CircleShape),
        )
    }
}
