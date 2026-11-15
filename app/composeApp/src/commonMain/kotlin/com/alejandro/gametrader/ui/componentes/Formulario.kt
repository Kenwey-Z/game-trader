package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.ImageFormat
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.compressImage
import com.alejandro.gametrader.ui.plataforma.girarFoto
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Lado mayor de las fotos al subirlas: suficiente para verlas bien y muy por debajo del límite de 5 MB
private const val LADO_MAXIMO_FOTO = 1600
// La usa también el giro de fotos de cada plataforma
const val CALIDAD_JPEG = 85

// Fila con un texto y un interruptor; se puede pulsar en toda la fila, no solo en el interruptor
@Composable
fun FilaInterruptor(texto: String, valor: Boolean, alCambiar: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(value = valor, role = Role.Switch, onValueChange = alCambiar)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = valor, onCheckedChange = null)
    }
}

// Lee una foto elegida en la galería o hecha con la cámara y la convierte en un JPEG más pequeño.
// Si no se puede leer, devuelve null
suspend fun prepararFoto(archivo: PlatformFile): ByteArray? = try {
    FileKit.compressImage(
        bytes = archivo.readBytes(),
        imageFormat = ImageFormat.JPEG,
        quality = CALIDAD_JPEG,
        maxWidth = LADO_MAXIMO_FOTO,
        maxHeight = LADO_MAXIMO_FOTO,
    )
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null
}

// Gira la foto un cuarto de vuelta a la derecha, fuera del hilo de la interfaz para que no se trabe
suspend fun girarFotoDerecha(bytes: ByteArray): ByteArray? = withContext(Dispatchers.Default) { girarFoto(bytes, 90) }
