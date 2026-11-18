package com.alejandro.gametrader.ui.componentes

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.cargando
import com.alejandro.gametrader.recursos.reintentar
import org.jetbrains.compose.resources.stringResource

// Los tres estados que tiene cada pantalla además del contenido: cargando, error y vacío

@Composable
fun EstadoCargando(modifier: Modifier = Modifier) {
    val descripcion = stringResource(Res.string.cargando)
    Box(modifier.fillMaxSize().semantics { contentDescription = descripcion }, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

// Error con un botón "Reintentar". Se usa cuando no hay datos que mostrar
@Composable
fun EstadoError(
    mensaje: Mensaje,
    alReintentar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EstadoInformativo(
        icono = Icons.Outlined.CloudOff,
        titulo = null,
        texto = mensaje.texto(),
        modifier = modifier,
    ) {
        OutlinedButton(onClick = alReintentar) { Text(stringResource(Res.string.reintentar)) }
    }
}

// Lista sin resultados: un icono, un título y una explicación
@Composable
fun EstadoVacio(
    icono: ImageVector,
    titulo: String,
    texto: String,
    modifier: Modifier = Modifier,
    accion: @Composable (() -> Unit)? = null,
) {
    EstadoInformativo(icono, titulo, texto, modifier, accion)
}

@Composable
private fun EstadoInformativo(
    icono: ImageVector,
    titulo: String?,
    texto: String,
    modifier: Modifier = Modifier,
    accion: @Composable (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        if (titulo != null) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
        }
        Text(
            texto,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (accion != null) {
            Spacer(Modifier.height(20.dp))
            accion()
        }
    }
}

// Bloque gris con un brillo que lo recorre mientras carga el contenido real (placeholder animado)
@Composable
fun BloqueCargando(modifier: Modifier = Modifier, altura: Dp = 16.dp) {
    val transicion = rememberInfiniteTransition()
    // Posición del brillo: entra por la izquierda y sale por la derecha, una y otra vez
    val avance by transicion.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1300, easing = LinearEasing), RepeatMode.Restart),
    )
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val brillo = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(
        modifier
            .fillMaxWidth()
            .height(altura)
            .clip(RoundedCornerShape(8.dp))
            .drawWithCache {
                val ancho = size.width
                val pincel = Brush.linearGradient(
                    colors = listOf(base, brillo, base),
                    start = Offset(ancho * (avance - 0.5f), 0f),
                    end = Offset(ancho * (avance + 0.5f), size.height),
                )
                onDrawBehind { drawRect(pincel) }
            },
    )
}
