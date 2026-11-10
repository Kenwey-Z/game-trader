package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.FotoResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Foto
import com.alejandro.gametrader.api.model.Rol
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.FotoRepository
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

// Datos que necesita el controlador para enviar una foto como flujo de bytes
data class FotoDescarga(
    val ruta: Path,
    val tipoContenido: String,
    val tamano: Long,
)

// Las fotos se guardan como archivos en una carpeta del servidor; en la base de datos va solo su nombre
@Service
class FotoService(
    private val anuncioRepository: AnuncioRepository,
    private val fotoRepository: FotoRepository,
    @Value("\${app.fotos.directorio}") directorio: String,
    @param:Value("\${app.fotos.maximo-por-anuncio}") private val maximoPorAnuncio: Int,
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
        log.info("Las fotos se guardan en {}", carpeta)
    }

    // Guarda la foto en disco y la añade al final del anuncio. Solo puede hacerlo su vendedor
    @Transactional
    fun subir(usuarioId: Long, anuncioId: Long, archivo: MultipartFile): FotoResponse {
        val anuncio = anuncioRepository.findById(anuncioId)
            .orElseThrow { ApiException.noEncontrado("El anuncio no existe") }
        if (anuncio.vendedor.id != usuarioId) {
            throw ApiException.prohibido("Este anuncio no es tuyo")
        }
        if (anuncio.fotos.size >= maximoPorAnuncio) {
            throw ApiException.conflicto("Un anuncio puede tener como máximo $maximoPorAnuncio fotos")
        }
        if (archivo.isEmpty) {
            throw ApiException.peticionIncorrecta("El archivo está vacío")
        }
        val extension = extensiones[archivo.contentType]
            ?: throw ApiException.peticionIncorrecta("Solo se admiten fotos JPG, PNG o WEBP")

        // Nombre aleatorio: evita choques entre archivos y que alguien adivine rutas
        val nombreArchivo = "${UUID.randomUUID()}.$extension"
        val destino = carpeta.resolve(nombreArchivo)

        // Se copia leyendo el flujo de entrada, sin cargar la foto entera en memoria
        try {
            archivo.inputStream.use { entrada -> Files.copy(entrada, destino) }
        } catch (e: IOException) {
            throw IllegalStateException("No se pudo guardar la foto", e)
        }
        // Si después falla la base de datos, el archivo no se queda huérfano
        borrarArchivosSiFalla(listOf(nombreArchivo))

        val posicion = (anuncio.fotos.maxOfOrNull { it.posicion } ?: 0) + 1
        val foto = Foto(anuncio = anuncio, archivo = nombreArchivo, posicion = posicion)
        anuncio.fotos.add(foto)
        return fotoRepository.save(foto).toResponse()
    }

    // Localiza el archivo de la foto en disco, comprobando que no se sale de la carpeta de fotos
    @Transactional(readOnly = true)
    fun abrir(id: Long): FotoDescarga {
        val foto = fotoRepository.findById(id)
            .orElseThrow { ApiException.noEncontrado("La foto no existe") }
        val ruta = carpeta.resolve(foto.archivo).normalize()
        if (!ruta.startsWith(carpeta) || !Files.isRegularFile(ruta)) {
            throw ApiException.noEncontrado("El archivo de la foto no existe")
        }
        val extension = foto.archivo.substringAfterLast('.', "").lowercase()
        val tipo = extensiones.entries.firstOrNull { it.value == extension }?.key ?: "application/octet-stream"
        return FotoDescarga(ruta, tipo, Files.size(ruta))
    }

    // Borra una foto. Lo puede hacer el vendedor del anuncio o un administrador
    @Transactional
    fun borrar(usuario: UsuarioAutenticado, id: Long) {
        val foto = fotoRepository.findById(id)
            .orElseThrow { ApiException.noEncontrado("La foto no existe") }
        val anuncio = foto.anuncio
        if (anuncio.vendedor.id != usuario.id && usuario.rol != Rol.ADMIN) {
            throw ApiException.prohibido("Esta foto no es tuya")
        }
        anuncio.fotos.remove(foto)
        fotoRepository.delete(foto)
        borrarArchivosAlConfirmar(listOf(foto.archivo))
    }

    // Los archivos se borran solo cuando la transacción se ha confirmado:
    // si algo falla y se deshace, las fotos siguen en su sitio
    fun borrarArchivosAlConfirmar(nombresArchivo: List<String>) {
        if (nombresArchivo.isEmpty()) return
        registrar(object : TransactionSynchronization {
            override fun afterCommit() = borrarArchivos(nombresArchivo)
        }) { borrarArchivos(nombresArchivo) }
    }

    private fun borrarArchivosSiFalla(nombresArchivo: List<String>) {
        registrar(object : TransactionSynchronization {
            override fun afterCompletion(status: Int) {
                if (status == TransactionSynchronization.STATUS_ROLLED_BACK) borrarArchivos(nombresArchivo)
            }
        }) { }
    }

    // Engancha la acción al final de la transacción; si no hay transacción, se ejecuta la alternativa
    private fun registrar(sincronizacion: TransactionSynchronization, sinTransaccion: () -> Unit) {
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
