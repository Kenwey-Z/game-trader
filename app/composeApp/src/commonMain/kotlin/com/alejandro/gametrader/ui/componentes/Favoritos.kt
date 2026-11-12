package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.ElementoBiblioteca
import com.alejandro.gametrader.modelo.MAXIMO_FAVORITOS
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.juegos_favoritos
import com.alejandro.gametrader.recursos.juegos_favoritos_explicacion
import org.jetbrains.compose.resources.stringResource

// Proporción de las carátulas de los favoritos: más altas que anchas, como la caja de un juego
private const val PROPORCION_CARATULA = 0.75f

// Los juegos favoritos de una biblioteca, destacados arriba: hasta MAXIMO_FAVORITOS carátulas en una fila.
// En mi biblioteca se ven también los huecos libres con una explicación, para saber que se pueden marcar
@Composable
fun FilaFavoritos(
    favoritos: List<ElementoBiblioteca>,
    urlFoto: (ElementoBiblioteca) -> String?,
    modifier: Modifier = Modifier,
    mostrarHuecos: Boolean = false,
    alPulsar: ((ElementoBiblioteca) -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(22.dp))
                Text(stringResource(Res.string.juegos_favoritos), style = MaterialTheme.typography.titleLarge)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(MAXIMO_FAVORITOS) { i ->
                    val elemento = favoritos.getOrNull(i)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (elemento != null) {
                            // Con sombra y color de tarjeta, para que la carátula se distinga del recuadro aunque no tenga foto
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shadowElevation = ELEVACION_TARJETA,
                                modifier = Modifier.fillMaxWidth().aspectRatio(PROPORCION_CARATULA),
                            ) {
                                FotoRemota(
                                    urlFoto(elemento),
                                    elemento.titulo,
                                    Modifier
                                        .fillMaxSize()
                                        .then(if (alPulsar != null) Modifier.clickable { alPulsar(elemento) } else Modifier),
                                )
                            }
                            Text(
                                elemento.titulo,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else if (mostrarHuecos) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(PROPORCION_CARATULA)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f)),
                            )
                        }
                    }
                }
            }
            if (mostrarHuecos && favoritos.size < MAXIMO_FAVORITOS) {
                Text(stringResource(Res.string.juegos_favoritos_explicacion), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
