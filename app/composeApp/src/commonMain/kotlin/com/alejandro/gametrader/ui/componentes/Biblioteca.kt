package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.modelo.ElementoBiblioteca
import com.alejandro.gametrader.modelo.Limites
import com.alejandro.gametrader.modelo.Valoracion
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.boton_enviar
import com.alejandro.gametrader.recursos.campo_comentario_valoracion
import com.alejandro.gametrader.recursos.campo_opcional
import com.alejandro.gametrader.recursos.cancelar
import com.alejandro.gametrader.recursos.elegir_estrellas
import com.alejandro.gametrader.recursos.es_favorito
import com.alejandro.gametrader.recursos.estrellas
import com.alejandro.gametrader.recursos.sin_valoracion_media
import com.alejandro.gametrader.recursos.valoracion_media
import com.alejandro.gametrader.recursos.valorar_explicacion
import com.alejandro.gametrader.recursos.valorar_titulo
import com.alejandro.gametrader.recursos.ver_foto
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Valoración en estrellas, de 0 a 5 y con medias estrellas (por ejemplo, una media de 3,5)
@Composable
fun Estrellas(
    valor: Double,
    modifier: Modifier = Modifier,
    tamano: Dp = 20.dp,
    color: Color = MaterialTheme.colorScheme.onSurface,
    descripcion: String? = null,
) {
    val enMitades = (valor * 2).roundToInt()
    val textoLector = descripcion ?: stringResource(Res.string.estrellas, (enMitades + 1) / 2)
    Row(modifier.semantics(mergeDescendants = true) { contentDescription = textoLector }) {
        repeat(5) { i ->
            val icono = when {
                enMitades >= (i + 1) * 2 -> Icons.Filled.Star
                enMitades == i * 2 + 1 -> Icons.AutoMirrored.Filled.StarHalf
                else -> Icons.Outlined.StarOutline
            }
            Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(tamano))
        }
    }
}

// Media de una biblioteca con sus estrellas y el número de valoraciones, o un aviso si aún no tiene
@Composable
fun ResumenValoracion(media: Double?, cantidad: Long, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Estrellas(media ?: 0.0)
        Text(
            if (media == null) stringResource(Res.string.sin_valoracion_media)
            else pluralStringResource(Res.plurals.valoracion_media, cantidad.toInt(), formatearMedia(media), cantidad.toInt()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// 3.5 se escribe "3,5", con coma decimal
fun formatearMedia(media: Double): String {
    val decimas = (media * 10).roundToInt()
    return "${decimas / 10},${decimas % 10}"
}

// Tarjeta de un objeto de biblioteca: la foto, el título, la plataforma y su estado. Debajo se
// pueden poner acciones (por ejemplo, "Hacer oferta" en el perfil de otro usuario)
@Composable
fun TarjetaElemento(
    elemento: ElementoBiblioteca,
    urlFoto: String?,
    modifier: Modifier = Modifier,
    alPulsar: (() -> Unit)? = null,
    menu: @Composable () -> Unit = {},
    acciones: @Composable ColumnScope.() -> Unit = {},
) {
    // Si tiene foto, al tocarla se ve en grande
    var ampliada by rememberSaveable { mutableStateOf(false) }
    if (ampliada && urlFoto != null) VisorFoto(urlFoto, alCerrar = { ampliada = false })
    val contenido: @Composable ColumnScope.() -> Unit = {
        val tocarFoto = if (urlFoto != null) Modifier.clickable(onClickLabel = stringResource(Res.string.ver_foto)) { ampliada = true } else Modifier
        FotoRemota(urlFoto, elemento.titulo, Modifier.fillMaxWidth().aspectRatio(1f).then(tocarFoto))
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                if (elemento.destacado) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = stringResource(Res.string.es_favorito),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 4.dp, top = 2.dp).size(18.dp),
                    )
                }
                Text(
                    elemento.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                menu()
            }
            Text(elemento.plataforma, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(elemento.conservacion.texto()) + " · " +
                    textoFichaRetro(elemento.conservacion, elemento.incluyeCaja, elemento.incluyeManual, elemento.region),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            elemento.comentario?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            acciones()
        }
    }
    val colores = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    if (alPulsar != null) Card(onClick = alPulsar, modifier = modifier, colors = colores, shape = MaterialTheme.shapes.large, elevation = CardDefaults.cardElevation(ELEVACION_TARJETA), content = contenido)
    else Card(modifier = modifier, colors = colores, shape = MaterialTheme.shapes.large, elevation = CardDefaults.cardElevation(ELEVACION_TARJETA), content = contenido)
}

// Diálogo para valorar una biblioteca: de 1 a 5 estrellas y un comentario opcional
@Composable
fun DialogoValoracion(
    puntuacionInicial: Int,
    comentarioInicial: String,
    enviando: Boolean,
    error: Mensaje?,
    alEnviar: (Int, String) -> Unit,
    alCancelar: () -> Unit,
) {
    var puntuacion by rememberSaveable { mutableIntStateOf(puntuacionInicial) }
    var comentario by rememberSaveable { mutableStateOf(comentarioInicial) }
    var sinPuntuacion by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!enviando) alCancelar() },
        title = { Text(stringResource(Res.string.valorar_titulo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.valorar_explicacion))
                // Cada estrella es un botón; las elegidas se ven rellenas
                Row(Modifier.selectableGroup()) {
                    (1..5).forEach { valor ->
                        Icon(
                            imageVector = if (valor <= puntuacion) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = stringResource(Res.string.estrellas, valor),
                            modifier = Modifier
                                .size(48.dp)
                                .selectable(selected = valor == puntuacion, role = Role.RadioButton) {
                                    puntuacion = valor
                                    sinPuntuacion = false
                                }
                                .padding(8.dp),
                        )
                    }
                }
                if (sinPuntuacion) {
                    Text(stringResource(Res.string.elegir_estrellas), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                CampoTexto(
                    valor = comentario,
                    alCambiar = { comentario = it },
                    etiqueta = stringResource(Res.string.campo_opcional, stringResource(Res.string.campo_comentario_valoracion)),
                    maximo = Limites.VALORACION,
                    error = com.alejandro.gametrader.modelo.Validacion.opcional(comentario, Limites.VALORACION),
                    unaLinea = false,
                    lineasMinimas = 2,
                    accionTeclado = ImeAction.Default,
                )
                error?.let { Aviso(it.texto(), esError = true) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (puntuacion == 0) sinPuntuacion = true
                    else if (comentario.trim().length <= 500) alEnviar(puntuacion, comentario)
                },
                enabled = !enviando,
            ) {
                if (enviando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(stringResource(Res.string.boton_enviar))
            }
        },
        dismissButton = {
            TextButton(onClick = alCancelar, enabled = !enviando) { Text(stringResource(Res.string.cancelar)) }
        },
    )
}

// Una valoración de una biblioteca: estrellas, quién y cuándo, y su comentario si lo tiene.
// Se usa en el perfil público y en mi perfil. Al tocarla se abre el perfil de quien la hizo
@Composable
fun FilaValoracion(valoracion: Valoracion, alAbrirPerfil: (Long) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable { alAbrirPerfil(valoracion.autor.id) }.padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Avatar(valoracion.autor.nombre, valoracion.autor.fotoUrl, Modifier.size(28.dp))
            Estrellas(valoracion.puntuacion.toDouble(), tamano = 16.dp)
            Text(
                valoracion.autor.nombre + " · " + formatearFecha(valoracion.fecha),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        valoracion.comentario?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}
