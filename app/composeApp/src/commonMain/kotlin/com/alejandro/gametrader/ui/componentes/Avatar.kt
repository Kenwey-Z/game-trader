package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.alejandro.gametrader.modelo.primerSimbolo
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.ver_foto
import org.jetbrains.compose.resources.stringResource

// Foto de perfil redonda. Si el usuario no tiene foto, o mientras se descarga, se ve la inicial de su nombre.
// Al tocar la foto se abre a pantalla completa para verla con zoom (salvo con ampliable = false, cuando tocarla
// hace otra cosa, como abrir el perfil). El tamaño por defecto es 64 dp; se cambia
// con Modifier.size()
@Composable
fun Avatar(nombre: String, fotoUrl: String?, modifier: Modifier = Modifier, ampliable: Boolean = true) {
    val forma = modifier.size(64.dp).clip(CircleShape)
    if (fotoUrl == null) {
        Inicial(nombre, forma)
        return
    }
    val url = LocalContenedor.current.api.urlCompleta(fotoUrl)
    var ampliada by rememberSaveable { mutableStateOf(false) }
    SubcomposeAsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = if (ampliable) forma.clickable(onClickLabel = stringResource(Res.string.ver_foto)) { ampliada = true } else forma,
        loading = { Inicial(nombre, Modifier.fillMaxSize()) },
        error = { Inicial(nombre, Modifier.fillMaxSize()) },
    )
    if (ampliada) VisorFoto(url, alCerrar = { ampliada = false })
}

// Círculo con la inicial del nombre, para quien no tiene foto
@Composable
private fun Inicial(nombre: String, modifier: Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
        Text(nombre.primerSimbolo().uppercase(), style = MaterialTheme.typography.headlineMedium)
    }
}

// "@usuario" debajo del nombre, en gris. Si no hay nombre de usuario no se pinta nada
@Composable
fun NombreUsuario(nombreUsuario: String) {
    if (nombreUsuario.isBlank()) return
    Text("@$nombreUsuario", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
