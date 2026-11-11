package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.ErrorCampo
import com.alejandro.gametrader.modelo.Plataforma
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.campo_titulo
import com.alejandro.gametrader.recursos.estrellas_media
import com.alejandro.gametrader.recursos.filtro_plataforma
import com.alejandro.gametrader.recursos.filtro_tipo
import org.jetbrains.compose.resources.stringResource

// Puntuación en medias estrellas (1 a 10) escrita como estrellas: 9 -> "4,5"
fun puntuacionEnEstrellas(medias: Int): String = if (medias % 2 == 0) "${medias / 2}" else "${medias / 2},5"

// Selector de estrellas con medias estrellas. Tocar una estrella la llena entera; tocarla otra vez la deja
// a la mitad. Así se elige de 0,5 a 5 sin necesidad de deslizar
@Composable
fun SelectorEstrellas(puntuacion: Int, alCambiar: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.selectableGroup()) {
        (1..5).forEach { estrella ->
            val llena = estrella * 2
            val icono = when {
                puntuacion >= llena -> Icons.Filled.Star
                puntuacion == llena - 1 -> Icons.AutoMirrored.Filled.StarHalf
                else -> Icons.Outlined.StarOutline
            }
            Icon(
                icono,
                contentDescription = stringResource(Res.string.estrellas_media, puntuacionEnEstrellas(llena)),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .size(48.dp)
                    .clickable(role = Role.Button) { alCambiar(if (puntuacion == llena) llena - 1 else llena) }
                    .padding(6.dp),
            )
        }
    }
}

// Los tres campos que identifican un juego: título, tipo y plataforma. Los usan las reseñas y los favoritos
@Composable
fun CamposJuego(
    titulo: String,
    tipo: TipoProducto?,
    plataformaId: Long?,
    plataformas: List<Plataforma>,
    errorTitulo: ErrorCampo?,
    errorTipo: ErrorCampo?,
    errorPlataforma: ErrorCampo?,
    alCambiarTitulo: (String) -> Unit,
    alCambiarTipo: (TipoProducto) -> Unit,
    alCambiarPlataforma: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        CampoTexto(titulo, alCambiarTitulo, stringResource(Res.string.campo_titulo), errorTitulo)
        GrupoChips(stringResource(Res.string.filtro_tipo), errorTipo) {
            TipoProducto.entries.forEach { opcion ->
                Chip(stringResource(opcion.texto()), tipo == opcion) { alCambiarTipo(opcion) }
            }
        }
        GrupoChips(stringResource(Res.string.filtro_plataforma), errorPlataforma) {
            plataformas.forEach { plataforma ->
                Chip(plataforma.nombre, plataformaId == plataforma.id) { alCambiarPlataforma(plataforma.id) }
            }
        }
    }
}
