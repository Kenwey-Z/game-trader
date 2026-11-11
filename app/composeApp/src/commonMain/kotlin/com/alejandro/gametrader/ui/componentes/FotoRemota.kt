package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.SubcomposeAsyncImage

// Foto descargada de la API con Coil. Mientras llega se ve un bloque animado y, si no hay foto
// o falla la descarga, el marcador neutro con el icono de mando
@Composable
fun FotoRemota(
    url: String?,
    descripcion: String?,
    modifier: Modifier = Modifier,
    escala: ContentScale = ContentScale.Crop,
) {
    if (url == null) {
        FotoSinImagen(modifier)
        return
    }
    SubcomposeAsyncImage(
        model = url,
        contentDescription = descripcion,
        contentScale = escala,
        modifier = modifier,
        loading = { BloqueCargando(Modifier.fillMaxSize()) },
        error = { FotoSinImagen(Modifier.fillMaxSize()) },
    )
}
