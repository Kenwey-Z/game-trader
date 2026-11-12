package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.exception.ApiException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import org.springframework.web.multipart.MultipartFile
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.UUID

// Datos que necesita un controlador para enviar una foto como flujo de bytes
data class FotoDescarga(
    val ruta: Path,
    val tipoContenido: String,
    val tamano: Long,
)

// Guarda las fotos (de anuncios y de bibliotecas) como archivos en una carpeta del servidor.
// En la base de datos solo se guarda el nombre del archivo
@Component
class AlmacenFotos(@Value("\${app.fotos.directorio}") directorio: String) {

    private val log = LoggerFactory.getLogger(javaClass)
    private val carpeta: Path = Paths.get(directorio).toAbsolutePath().normalize()

    private val extensiones = mapOf(
        "image/jpeg" to "jpg",
        "image/jpg" to "jpg",
        "image/png" to "png",
        "image/webp" to "webp",
    )

    init {
        Files.createDirectories(carpeta)
        log.info("Las fotos se guardan en {}", carpeta)
    }

    // Comprueba que es una imagen JPG, PNG o WEBP y la guarda con un nombre aleatorio.
    // Si después la transacción falla, el archivo se borra para que no se quede huérfano
    fun guardar(archivo: MultipartFile): String {
        if (archivo.isEmpty) {
            throw ApiException.peticionIncorrecta("El archivo está vacío")
        }
        val extension = extensiones[archivo.contentType]
            ?: throw ApiException.peticionIncorrecta("Solo se admiten fotos JPG, PNG o WEBP")
        // El tipo lo declara quien sube el archivo, así que también se comprueba que el contenido lo sea
        val cabecera = archivo.inputStream.use { it.readNBytes(12) }
        if (!esImagenDeTipo(cabecera, extension)) {
            throw ApiException.peticionIncorrecta("Solo se admiten fotos JPG, PNG o WEBP")
        }

        // Nombre aleatorio: evita choques entre archivos y que alguien adivine rutas
        val nombreArchivo = "${UUID.randomUUID()}.$extension"

        // Se copia leyendo el flujo de entrada, sin cargar la foto entera en memoria
        try {
            archivo.inputStream.use { entrada -> Files.copy(entrada, carpeta.resolve(nombreArchivo)) }
        } catch (e: IOException) {
            throw IllegalStateException("No se pudo guardar la foto", e)
        }
        alTerminarTransaccion(
            object : TransactionSynchronization {
                override fun afterCompletion(status: Int) {
                    if (status == TransactionSynchronization.STATUS_ROLLED_BACK) borrarArchivos(listOf(nombreArchivo))
                }
            },
        ) { }
        return nombreArchivo
    }

    // Localiza el archivo en disco, comprobando que no se sale de la carpeta de fotos
    fun abrir(nombreArchivo: String): FotoDescarga {
        val ruta = carpeta.resolve(nombreArchivo).normalize()
        if (!ruta.startsWith(carpeta) || !Files.isRegularFile(ruta)) {
            throw ApiException.noEncontrado("El archivo de la foto no existe")
        }
        val extension = nombreArchivo.substringAfterLast('.', "").lowercase()
        val tipo = extensiones.entries.firstOrNull { it.value == extension }?.key ?: "application/octet-stream"
        return FotoDescarga(ruta, tipo, Files.size(ruta))
    }

    // Los archivos se borran solo cuando la transacción se ha confirmado:
    // si algo falla y se deshace, las fotos siguen en su sitio
    fun borrarAlConfirmar(nombresArchivo: List<String>) {
        if (nombresArchivo.isEmpty()) return
        alTerminarTransaccion(
            object : TransactionSynchronization {
                override fun afterCommit() = borrarArchivos(nombresArchivo)
            },
        ) { borrarArchivos(nombresArchivo) }
    }

    // Engancha la acción al final de la transacción; si no hay transacción, se ejecuta la alternativa
    private fun alTerminarTransaccion(sincronizacion: TransactionSynchronization, sinTransaccion: () -> Unit) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(sincronizacion)
        } else {
            sinTransaccion()
        }
    }

    private fun borrarArchivos(nombresArchivo: List<String>) {
        nombresArchivo.forEach { nombreArchivo ->
            try {
                Files.deleteIfExists(carpeta.resolve(nombreArchivo).normalize())
            } catch (e: IOException) {
                log.warn("No se pudo borrar la foto {}", nombreArchivo, e)
            }
        }
    }
}

// Comprueba la "firma" de los primeros bytes de un archivo: todas las imágenes JPG, PNG y WEBP
// empiezan por unos bytes fijos, así que un archivo de otro tipo con la extensión cambiada no pasa
internal fun esImagenDeTipo(cabecera: ByteArray, extension: String): Boolean {
    fun empiezaPor(vararg bytes: Int) = cabecera.size >= bytes.size && bytes.indices.all { cabecera[it] == bytes[it].toByte() }
    return when (extension) {
        "jpg" -> empiezaPor(0xFF, 0xD8, 0xFF)
        "png" -> empiezaPor(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        "webp" -> empiezaPor(0x52, 0x49, 0x46, 0x46) && cabecera.size >= 12 &&
            String(cabecera, 8, 4, Charsets.US_ASCII) == "WEBP"
        else -> false
    }
}
