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

// La última versión de la app publicada en GitHub
data class VersionApp(
    val codigo: Long,
    val nombre: String,
    val notas: String?,
    val idArchivo: Long,
    val tamano: Long,
)

// Actualizaciones de la app. Cada vez que se sube algo a main, la acción de GitHub compila el APK firmado y lo
// publica como versión del repositorio. El repositorio es privado, así que la app no puede descargarlo: se lo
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

    private var enMemoria: VersionApp? = null
    private var consultadaEn: Instant = Instant.EPOCH

    val configurada: Boolean get() = token.isNotBlank()

    // Null si no hay token configurado o si todavía no se ha publicado ningún APK
    @Synchronized
    fun ultimaVersion(): VersionApp? {
        if (!configurada) return null
        if (Duration.between(consultadaEn, Instant.now()) < TIEMPO_CACHE) return enMemoria
        val respuesta = enviar(peticionGitHub("https://api.github.com/repos/$repositorio/releases/latest"), HttpResponse.BodyHandlers.ofString())
        enMemoria = when (respuesta.statusCode()) {
            200 -> leerVersion(respuesta.body())
            404 -> null
            else -> throw ApiException(HttpStatus.BAD_GATEWAY, "GitHub no responde. Inténtalo más tarde")
        }
        consultadaEn = Instant.now()
        return enMemoria
    }

    // Abre la descarga del APK en GitHub y devuelve el flujo de bytes, para irlo pasando al móvil sin guardarlo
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

    // Lee la respuesta de GitHub. Si la versión no tiene un APK o su etiqueta no es "apk-<número>", se ignora
    fun leerVersion(cuerpo: String): VersionApp? {
        val version = json.readTree(cuerpo)
        val codigo = codigoDeEtiqueta(version.path("tag_name").asText()) ?: return null
        val apk = version.path("assets").firstOrNull { it.path("name").asText().endsWith(".apk") } ?: return null
        return VersionApp(
            codigo = codigo,
            nombre = version.path("name").asText().ifBlank { "$codigo" },
            notas = version.path("body").asText().ifBlank { null },
            idArchivo = apk.path("id").asLong(),
            tamano = apk.path("size").asLong(),
        )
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
