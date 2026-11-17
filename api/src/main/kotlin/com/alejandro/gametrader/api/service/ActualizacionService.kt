package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.exception.ApiException
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import java.io.InputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant

// Prefijo de las etiquetas que crea la acción de GitHub para cada APK: "apk-105" es el versionCode 105
const val PREFIJO_ETIQUETA_APK = "apk-"

// Cuánto tiempo se guarda en memoria la última versión, para no preguntar a GitHub en cada petición
private val TIEMPO_CACHE: Duration = Duration.ofMinutes(10)

// Si a la última versión aún le falta el archivo de alguna plataforma (GitHub publica el APK unos minutos antes que el
// instalador de Windows), se vuelve a preguntar mucho antes, para que los ordenadores no tarden 10 minutos en verla
private val TIEMPO_CACHE_INCOMPLETA: Duration = Duration.ofMinutes(1)

// Para qué plataforma es el archivo: el APK de Android o el instalador de Windows de la versión de escritorio. Los
// dos van en la misma versión de GitHub
enum class PlataformaActualizacion(val extension: String, val tipoContenido: String) {
    ANDROID(".apk", "application/vnd.android.package-archive"),
    ESCRITORIO(".exe", "application/vnd.microsoft.portable-executable"),
}

// La última versión de la app publicada en GitHub
data class VersionApp(
    val codigo: Long,
    val nombre: String,
    val notas: String?,
    val idArchivo: Long,
    val tamano: Long,
)

// Actualizaciones de la app. Cada vez que se sube algo a main, la acción de GitHub compila el APK firmado y el
// instalador de Windows, y los publica como versión del repositorio. El repositorio es privado, así que la app no puede descargarlo: se lo
// pide a la API, que tiene el token de GitHub. Así el token nunca sale del servidor
@Service
class ActualizacionService(
    @Value("\${app.github.repositorio}") private val repositorio: String,
    @Value("\${app.github.token:}") private val token: String,
    private val json: ObjectMapper,
) {
    // Sin seguir redirecciones: GitHub redirige la descarga a otro servidor, al que no hay que mandarle el token
    private val cliente = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .followRedirects(HttpClient.Redirect.NEVER)
        .build()

    // La respuesta de GitHub sobre la última versión (null si no hay ninguna), con los archivos de las dos plataformas
    private var enMemoria: String? = null
    private var consultadaEn: Instant = Instant.EPOCH
    private var tiempoCache: Duration = TIEMPO_CACHE

    val configurada: Boolean get() = token.isNotBlank()

    // La última versión con archivo para esa plataforma. Null si no hay token configurado, si todavía no se ha
    // publicado nada o si la última versión no trae archivo para esa plataforma
    @Synchronized
    fun ultimaVersion(plataforma: PlataformaActualizacion = PlataformaActualizacion.ANDROID): VersionApp? {
        if (!configurada) return null
        if (Duration.between(consultadaEn, Instant.now()) < tiempoCache) return enMemoria?.let { leerVersion(it, plataforma) }
        val respuesta = enviar(peticionGitHub("https://api.github.com/repos/$repositorio/releases/latest"), HttpResponse.BodyHandlers.ofString())
        enMemoria = when (respuesta.statusCode()) {
            200 -> respuesta.body()
            404 -> null
            else -> throw ApiException(HttpStatus.BAD_GATEWAY, "GitHub no responde. Inténtalo más tarde")
        }
        consultadaEn = Instant.now()
        tiempoCache = enMemoria?.let { tiempoCache(it) } ?: TIEMPO_CACHE
        return enMemoria?.let { leerVersion(it, plataforma) }
    }

    // Abre la descarga del archivo (APK o instalador) en GitHub y devuelve el flujo de bytes, para irlo pasando al móvil sin guardarlo
    // entero en memoria. Se abre antes de empezar a responder: así, si GitHub falla, el móvil recibe un error
    // normal en vez de un APK cortado. Quien lo llama tiene que cerrar el flujo
    fun abrirDescarga(version: VersionApp): InputStream {
        // setHeader sustituye el Accept de JSON: con los dos, GitHub devuelve la ficha del archivo y no el archivo
        val peticion = peticionGitHub("https://api.github.com/repos/$repositorio/releases/assets/${version.idArchivo}")
            .setHeader("Accept", "application/octet-stream")
        val redireccion = enviar(peticion, HttpResponse.BodyHandlers.discarding())
        val destino = redireccion.headers().firstValue("location").orElseThrow {
            ApiException(HttpStatus.BAD_GATEWAY, "No se ha podido descargar la actualización")
        }
        val archivo = enviar(HttpRequest.newBuilder(URI(destino)).timeout(Duration.ofMinutes(5)), HttpResponse.BodyHandlers.ofInputStream())
        if (archivo.statusCode() != 200) {
            archivo.body().close()
            throw ApiException(HttpStatus.BAD_GATEWAY, "No se ha podido descargar la actualización")
        }
        return archivo.body()
    }

    // Lee la respuesta de GitHub. Si la versión no tiene archivo para esa plataforma o su etiqueta no es
    // "apk-<número>", se ignora
    fun leerVersion(cuerpo: String, plataforma: PlataformaActualizacion = PlataformaActualizacion.ANDROID): VersionApp? {
        val version = json.readTree(cuerpo)
        val codigo = codigoDeEtiqueta(version.path("tag_name").asText()) ?: return null
        val archivo = version.path("assets").firstOrNull { it.path("name").asText().endsWith(plataforma.extension) } ?: return null
        return VersionApp(
            codigo = codigo,
            nombre = version.path("name").asText().ifBlank { "$codigo" },
            notas = version.path("body").asText().ifBlank { null },
            idArchivo = archivo.path("id").asLong(),
            tamano = archivo.path("size").asLong(),
        )
    }

    // Cuánto se puede guardar esta respuesta: poco si a la versión aún le falta el archivo de alguna plataforma
    fun tiempoCache(cuerpo: String): Duration {
        val nombres = json.readTree(cuerpo).path("assets").map { it.path("name").asText() }
        val completa = PlataformaActualizacion.entries.all { plataforma -> nombres.any { it.endsWith(plataforma.extension) } }
        return if (completa) TIEMPO_CACHE else TIEMPO_CACHE_INCOMPLETA
    }

    private fun peticionGitHub(url: String): HttpRequest.Builder =
        HttpRequest.newBuilder(URI(url))
            .timeout(Duration.ofSeconds(20))
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")

    private fun <T> enviar(peticion: HttpRequest.Builder, lector: HttpResponse.BodyHandler<T>): HttpResponse<T> =
        try {
            cliente.send(peticion.build(), lector)
        } catch (e: java.io.IOException) {
            throw ApiException(HttpStatus.BAD_GATEWAY, "GitHub no responde. Inténtalo más tarde")
        }
}

// "apk-105" -> 105. Cualquier otra etiqueta -> null
fun codigoDeEtiqueta(etiqueta: String): Long? =
    etiqueta.takeIf { it.startsWith(PREFIJO_ETIQUETA_APK) }?.removePrefix(PREFIJO_ETIQUETA_APK)?.toLongOrNull()
