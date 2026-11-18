package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import com.alejandro.gametrader.modelo.JuegoCatalogo
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.caratula_de
import com.alejandro.gametrader.recursos.catalogo_elegido
import com.alejandro.gametrader.recursos.catalogo_quitar
import com.alejandro.gametrader.recursos.catalogo_resultados
import com.alejandro.gametrader.recursos.region_ntsc_j
import com.alejandro.gametrader.recursos.region_ntsc_u
import com.alejandro.gametrader.recursos.region_otra
import com.alejandro.gametrader.recursos.region_pal
import com.alejandro.gametrader.recursos.region_pal_esp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Texto de cada región en la app
fun RegionJuego.texto(): StringResource = when (this) {
    RegionJuego.PAL_ESP -> Res.string.region_pal_esp
    RegionJuego.PAL -> Res.string.region_pal
    RegionJuego.NTSC_U -> Res.string.region_ntsc_u
    RegionJuego.NTSC_J -> Res.string.region_ntsc_j
    RegionJuego.OTRA -> Res.string.region_otra
}

// Carátula pequeña de un juego del catálogo, en proporción de caja (3:4). Sin carátula, el marcador neutro
@Composable
fun CaratulaJuego(url: String?, titulo: String, modifier: Modifier = Modifier) {
    FotoRemota(
        url = url,
        descripcion = stringResource(Res.string.caratula_de, titulo),
        modifier = modifier.clip(RoundedCornerShape(6.dp)),
    )
}

// Plataforma, región y código de serie de un juego, en una línea: "PlayStation · PAL España · SCES-00900"
@Composable
fun datosJuego(juego: JuegoCatalogo): String =
    listOfNotNull(juego.plataforma, stringResource(juego.region.texto()), juego.codigoSerie).joinToString(" · ")

// Resultados del buscador del catálogo debajo del campo de título: carátula, título y sus datos. Al pulsar uno se
// elige. Si no hay resultados no se pinta nada
@Composable
fun ResultadosCatalogo(
    juegos: List<JuegoCatalogo>,
    urlCaratula: (JuegoCatalogo) -> String?,
    alElegir: (JuegoCatalogo) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (juegos.isEmpty()) return
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(ELEVACION_TARJETA),
    ) {
        Text(
            stringResource(Res.string.catalogo_resultados),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
        )
        juegos.forEach { juego ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { alElegir(juego) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                CaratulaJuego(urlCaratula(juego), juego.titulo, Modifier.size(width = 42.dp, height = 56.dp))
                Column(Modifier.weight(1f)) {
                    Text(juego.titulo, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        datosJuego(juego),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// El juego del catálogo elegido en un formulario, con su carátula. La X lo quita y el título se queda para escribirlo a
// mano
@Composable
fun JuegoCatalogoElegido(juego: JuegoCatalogo, urlCaratula: String?, alQuitar: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        CaratulaJuego(urlCaratula, juego.titulo, Modifier.size(width = 42.dp, height = 56.dp))
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(Res.string.catalogo_elegido, juego.titulo),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(datosJuego(juego), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = alQuitar) {
            Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.catalogo_quitar))
        }
    }
}
