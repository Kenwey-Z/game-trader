package com.alejandro.gametrader.ui.componentes

import androidx.compose.runtime.Composable
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import io.ktor.client.HttpClient
import okio.FileSystem

// Tamaño máximo de la caché de fotos en disco
private const val CACHE_FOTOS_BYTES = 100L * 1024 * 1024

// Configura Coil, la librería que descarga y muestra las fotos: usa el mismo cliente HTTP que la API
// y guarda las fotos en caché (en memoria y en disco) para no descargarlas otra vez al hacer scroll
@Composable
fun ConfigurarCargadorImagenes(clienteHttp: HttpClient) {
    setSingletonImageLoaderFactory { contexto ->
        ImageLoader.Builder(contexto)
            .components { add(KtorNetworkFetcherFactory(httpClient = { clienteHttp })) }
            .memoryCache { MemoryCache.Builder().maxSizePercent(contexto, 0.25).build() }
            .diskCache {
                DiskCache.Builder()
                    .directory(FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "gametrader_fotos")
                    .maxSizeBytes(CACHE_FOTOS_BYTES)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
