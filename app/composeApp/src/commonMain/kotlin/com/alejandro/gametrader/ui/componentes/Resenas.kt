package com.alejandro.gametrader.ui.componentes

import com.alejandro.gametrader.LocalContenedor
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.PUNTUACION_MAXIMA_RESENA
import com.alejandro.gametrader.modelo.Resena
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.dar_me_gusta
import com.alejandro.gametrader.recursos.me_gustas
import com.alejandro.gametrader.recursos.numero_comentarios
import com.alejandro.gametrader.recursos.puntuacion_estrellas
import com.alejandro.gametrader.recursos.quitar_me_gusta
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

// Una puntuación en medias estrellas como se lee: 9 es "4,5" y 8 es "4"
fun formatearEstrellas(puntuacion: Int): String =
    if (puntuacion % 2 == 0) "${puntuacion / 2}" else "${puntuacion / 2},5"

// Tarjeta de una reseña: el juego, sus estrellas, el texto y la fecha, y debajo sus "me gusta" y comentarios.
// En el feed se ve también el autor, que se puede pulsar para abrir su perfil
@Composable
fun TarjetaResena(
    resena: Resena,
    modifier: Modifier = Modifier,
    alPulsarAutor: (() -> Unit)? = null,
    alPulsarMeGusta: (() -> Unit)? = null,
    alAbrirComentarios: (() -> Unit)? = null,
    menu: @Composable () -> Unit = {},
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(ELEVACION_TARJETA),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Si la reseña es de un juego del catálogo con carátula, se ve a la izquierda
                resena.juego?.takeIf { it.caratulaUrl != null }?.let { juego ->
                    CaratulaJuego(
                        LocalContenedor.current.catalogo.urlCaratula(juego),
                        juego.titulo,
                        Modifier.padding(top = 4.dp, end = 12.dp).size(width = 48.dp, height = 64.dp),
                    )
                }
                Column(Modifier.weight(1f).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (alPulsarAutor != null) {
                        Text(
                            resena.autor.nombre,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable(onClick = alPulsarAutor),
                        )
                    }
                    Text(
                        resena.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        nombrePlataforma(resena.plataforma) + " · " + formatearFecha(resena.fecha),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                menu()
            }
            Estrellas(
                valor = resena.puntuacion / 2.0,
                tamano = 18.dp,
                color = MaterialTheme.colorScheme.primary,
                descripcion = stringResource(Res.string.puntuacion_estrellas, formatearEstrellas(resena.puntuacion)),
            )
            resena.texto?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 12.dp))
            }
            if (alPulsarMeGusta != null || alAbrirComentarios != null) {
                PieResena(resena, alPulsarMeGusta, alAbrirComentarios)
            }
        }
    }
}

// Corazón de "me gusta" y botón de comentarios, cada uno con su número. Si no se pasa una acción, ese botón no sale
@Composable
fun PieResena(resena: Resena, alPulsarMeGusta: (() -> Unit)?, alAbrirComentarios: (() -> Unit)?) {
    Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (alPulsarMeGusta != null) {
            val descripcion = pluralStringResource(Res.plurals.me_gustas, resena.meGustas.toInt(), resena.meGustas.toInt()) +
                ". " + stringResource(if (resena.meGustaAMi) Res.string.quitar_me_gusta else Res.string.dar_me_gusta)
            TextButton(onClick = alPulsarMeGusta, modifier = Modifier.semantics { contentDescription = descripcion }) {
                Icon(
                    if (resena.meGustaAMi) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Text(resena.meGustas.toString(), modifier = Modifier.padding(start = 6.dp))
            }
        }
        if (alAbrirComentarios != null) {
            val descripcion = pluralStringResource(Res.plurals.numero_comentarios, resena.numeroComentarios.toInt(), resena.numeroComentarios.toInt())
            TextButton(onClick = alAbrirComentarios, modifier = Modifier.semantics { contentDescription = descripcion }) {
                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(resena.numeroComentarios.toString(), modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

// Para elegir de media a 5 estrellas: pulsar la mitad izquierda de una estrella elige media, y la
// derecha, la estrella entera. Con un lector de pantalla se cambia como un control deslizante
@Composable
fun SelectorEstrellas(puntuacion: Int, alCambiar: (Int) -> Unit, modifier: Modifier = Modifier) {
    val cambio by rememberUpdatedState(alCambiar)
    val descripcion = stringResource(Res.string.puntuacion_estrellas, formatearEstrellas(puntuacion))
    Row(
        modifier.semantics(mergeDescendants = true) {
            contentDescription = descripcion
            progressBarRangeInfo = ProgressBarRangeInfo(puntuacion.toFloat(), 0f..PUNTUACION_MAXIMA_RESENA.toFloat(), PUNTUACION_MAXIMA_RESENA - 1)
            setProgress { valor ->
                cambio(valor.roundToInt())
                true
            }
        },
    ) {
        repeat(PUNTUACION_MAXIMA_RESENA / 2) { i ->
            val icono = when {
                puntuacion >= (i + 1) * 2 -> Icons.Filled.Star
                puntuacion == i * 2 + 1 -> Icons.AutoMirrored.Filled.StarHalf
                else -> Icons.Outlined.StarOutline
            }
            Icon(
                icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(48.dp)
                    .pointerInput(i) {
                        detectTapGestures { posicion -> cambio(if (posicion.x < size.width / 2) i * 2 + 1 else i * 2 + 2) }
                    }
                    .padding(4.dp),
            )
        }
    }
}
