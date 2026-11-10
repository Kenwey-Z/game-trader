package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.ImagenResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.ImagenAnuncio
import com.alejandro.gametrader.api.model.Rol
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.ImagenAnuncioRepository
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import org.springframework.web.multipart.MultipartFile
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.UUID

// Datos que necesita el controlador para enviar una imagen como flujo de bytes
data class ImagenDescarga(
    val ruta: Path,
    val tipoContenido: String,
    val tamano: Long,
)

// Las fotos se guardan como archivos en una carpeta del servidor; en la base de datos va solo su nombre
@Service
class ImagenService(
    private val anuncioRepository: AnuncioRepository,
    private val imagenRepository: ImagenAnuncioRepository,
    @Value("\${app.imagenes.directorio}") directorio: String,
    @Value("\${app.imagenes.maximo-por-anuncio}") private val maximoPorAnuncio: Int,
) {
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
        log.info("Las imágenes se guardan en {}", carpeta)
    }

    @Transactional
    fun subir(usuarioId: Long, anuncioId: Long, archivo: MultipartFile): ImagenResponse {
        val anuncio = anuncioRepository.findById(anuncioId)
            .orElseThrow { ApiException.noEncontrado("El anuncio no existe") }
        if (anuncio.vendedor.id != usuarioId) {
            throw ApiException.prohibido("Este anuncio no es tuyo")
        }
        if (anuncio.imagenes.size >= maximoPorAnuncio) {
            throw ApiException.conflicto("Un anuncio puede tener como máximo $maximoPorAnuncio fotos")
        }
        if (archivo.isEmpty) {
            throw ApiException.peticionIncorrecta("El archivo está vacío")
        }
        val extension = extensiones[archivo.contentType]
            ?: throw ApiException.peticionIncorrecta("Solo se admiten imágenes JPG, PNG o WEBP")

        // Nombre aleatorio: evita choques entre archivos y que alguien adivine rutas
        val nombre = "${UUID.randomUUID()}.$extension"
        val destino = carpeta.resolve(nombre)

        // Se copia leyendo el flujo de entrada, sin cargar la imagen entera en memoria
        try {
            archivo.inputStream.use { entrada -> Files.copy(entrada, destino) }
        } catch (e: IOException) {
            throw IllegalStateException("No se pudo guardar la imagen", e)
        }
        // Si después falla la base de datos, el archivo no se queda huérfano
        borrarArchivosSiFalla(listOf(nombre))

        val orden = (anuncio.imagenes.maxOfOrNull { it.orden } ?: 0) + 1
        val imagen = ImagenAnuncio(anuncio = anuncio, ruta = nombre, orden = orden)
        anuncio.imagenes.add(imagen)
        return imagenRepository.save(imagen).toResponse()
    }

    @Transactional(readOnly = true)
    fun abrir(id: Long): ImagenDescarga {
        val imagen = imagenRepository.findById(id)
            .orElseThrow { ApiException.noEncontrado("La imagen no existe") }
        val ruta = carpeta.resolve(imagen.ruta).normalize()
        if (!ruta.startsWith(carpeta) || !Files.isRegularFile(ruta)) {
            throw ApiException.noEncontrado("El archivo de la imagen no existe")
        }
        val extension = imagen.ruta.substringAfterLast('.', "").lowercase()
        val tipo = extensiones.entries.firstOrNull { it.value == extension }?.key ?: "application/octet-stream"
        return ImagenDescarga(ruta, tipo, Files.size(ruta))
    }

    @Transactional
    fun borrar(usuario: UsuarioAutenticado, id: Long) {
        val imagen = imagenRepository.findById(id)
            .orElseThrow { ApiException.noEncontrado("La imagen no existe") }
        val anuncio = imagen.anuncio
        if (anuncio.vendedor.id != usuario.id && usuario.rol != Rol.ADMIN) {
            throw ApiException.prohibido("Esta imagen no es tuya")
        }
        anuncio.imagenes.remove(imagen)
        imagenRepository.delete(imagen)
        borrarArchivosAlConfirmar(listOf(imagen.ruta))
    }

    // Los archivos se borran solo cuando la transacción se ha confirmado:
    // si algo falla y se deshace, las fotos siguen en su sitio
    fun borrarArchivosAlConfirmar(nombres: List<String>) {
        if (nombres.isEmpty()) return
        registrar(object : TransactionSynchronization {
            override fun afterCommit() = borrarArchivos(nombres)
        }) { borrarArchivos(nombres) }
    }

    private fun borrarArchivosSiFalla(nombres: List<String>) {
        registrar(object : TransactionSynchronization {
            override fun afterCompletion(status: Int) {
                if (status == TransactionSynchronization.STATUS_ROLLED_BACK) borrarArchivos(nombres)
            }
        }) { }
    }

    private fun registrar(sincronizacion: TransactionSynchronization, sinTransaccion: () -> Unit) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(sincronizacion)
        } else {
            sinTransaccion()
        }
    }

    private fun borrarArchivos(nombres: List<String>) {
        nombres.forEach { nombre ->
            try {
                Files.deleteIfExists(carpeta.resolve(nombre).normalize())
            } catch (e: IOException) {
                log.warn("No se pudo borrar la imagen {}", nombre, e)
            }
        }
    }
}
