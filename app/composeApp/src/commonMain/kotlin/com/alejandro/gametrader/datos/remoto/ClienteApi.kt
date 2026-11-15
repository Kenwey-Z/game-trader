package com.alejandro.gametrader.datos.remoto

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.onDownload
import io.ktor.client.plugins.timeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.delete
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlin.coroutines.CoroutineContext

// Motivos por los que la API puede cerrar la sesión: el token ha caducado o el usuario está bloqueado
enum class MotivoCierreSesion { CADUCADA, BLOQUEADA }

// La API ha respondido con un error. Lleva el código HTTP, el mensaje y los errores por campo
class ErrorApi(val estado: Int, val mensaje: String, val errores: Map<String, String>) : Exception(mensaje)

// No se ha podido hablar con la API: sin red, servidor apagado o dirección mal configurada
class ErrorSinConexion(causa: Throwable) : Exception(causa)

// Tiempo máximo para descargar una actualización de la app (5 minutos)
const val TIEMPO_MAXIMO_DESCARGA_MS = 300_000L

// Cliente HTTP de la API. Pone delante de cada ruta la URL del servidor configurada en Ajustes,
// añade el token de la sesión y convierte las respuestas de error en ErrorApi
class ClienteApi(
    motor: HttpClientEngine,
    private val urlServidor: () -> String,
    private val token: () -> String?,
    private val alCerrarseSesion: (MotivoCierreSesion) -> Unit,
    // Dónde se lee el JSON de las respuestas: fuera del hilo principal en la app. En las pruebas se lee
    // en el mismo hilo, para que ninguna respuesta llegue después de que la prueba haya terminado
    val contextoLectura: CoroutineContext = Dispatchers.Default,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    val cliente = HttpClient(motor) {
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            connectTimeoutMillis = 8_000
            requestTimeoutMillis = 30_000
        }
        expectSuccess = false
    }

    // Convierte una ruta relativa de la API (por ejemplo /api/fotos/3) en una URL completa
    fun urlCompleta(ruta: String): String = urlServidor().trimEnd('/') + ruta

    suspend inline fun <reified T> get(ruta: String, parametros: Map<String, Any?> = emptyMap()): T =
        ejecutar {
            get(urlCompleta(ruta)) {
                parametros.forEach { (nombre, valor) -> if (valor != null) parameter(nombre, valor) }
                autorizar()
            }
        }.leer()

    suspend inline fun <reified T> post(ruta: String, cuerpo: Any? = null): T =
        ejecutar {
            post(urlCompleta(ruta)) {
                autorizar()
                if (cuerpo != null) {
                    contentType(ContentType.Application.Json)
                    setBody(cuerpo)
                }
            }
        }.leer()

    suspend inline fun <reified T> put(ruta: String, cuerpo: Any): T =
        ejecutar {
            put(urlCompleta(ruta)) {
                autorizar()
                contentType(ContentType.Application.Json)
                setBody(cuerpo)
            }
        }.leer()

    suspend inline fun <reified T> patch(ruta: String, cuerpo: Any): T =
        ejecutar {
            patch(urlCompleta(ruta)) {
                autorizar()
                contentType(ContentType.Application.Json)
                setBody(cuerpo)
            }
        }.leer()

    suspend fun delete(ruta: String) {
        ejecutar { delete(urlCompleta(ruta)) { autorizar() } }
    }

    // POST sin respuesta, por ejemplo para cerrar la sesión en el servidor o pedir otro código por correo
    suspend fun postSinRespuesta(ruta: String, cuerpo: Any? = null) {
        ejecutar {
            post(urlCompleta(ruta)) {
                autorizar()
                if (cuerpo != null) {
                    contentType(ContentType.Application.Json)
                    setBody(cuerpo)
                }
            }
        }
    }

    // Sube un archivo como multipart/form-data en el campo "archivo". Los bytes se envían tal cual
    suspend inline fun <reified T> subirArchivo(ruta: String, bytes: ByteArray, nombre: String, tipo: String): T =
        ejecutar {
            post(urlCompleta(ruta)) {
                autorizar()
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append(
                                "archivo",
                                bytes,
                                Headers.build {
                                    append(HttpHeaders.ContentType, tipo)
                                    append(HttpHeaders.ContentDisposition, "filename=\"$nombre\"")
                                },
                            )
                        },
                    ),
                )
            }
        }.leer()

    // GET que puede responder 204 (sin contenido): entonces devuelve null
    suspend inline fun <reified T> getOpcional(ruta: String): T? {
        val respuesta = ejecutar { get(urlCompleta(ruta)) { autorizar() } }
        return if (respuesta.status == HttpStatusCode.NoContent) null else respuesta.leer()
    }

    // Descarga un archivo grande (el APK de una actualización) avisando del progreso, de 0 a 1. Tiene más
    // tiempo que las peticiones normales, porque en una wifi lenta puede tardar varios minutos
    suspend fun descargar(ruta: String, alProgreso: (Float) -> Unit): ByteArray =
        ejecutar {
            get(urlCompleta(ruta)) {
                autorizar()
                timeout { requestTimeoutMillis = TIEMPO_MAXIMO_DESCARGA_MS }
                onDownload { recibidos, total -> if (total != null && total > 0) alProgreso(recibidos.toFloat() / total) }
            }
        }.leer()

    // El JSON de la respuesta se convierte en objetos fuera del hilo principal: con listas largas (el catálogo,
    // el feed) así la interfaz no se queda un instante parada al llegar los datos
    suspend inline fun <reified T> HttpResponse.leer(): T = withContext(contextoLectura) { body<T>() }

    fun HttpRequestBuilder.autorizar() {
        token()?.let { bearerAuth(it) }
    }

    // Hace la petición y, si la API responde con un error, lo lanza como ErrorApi.
    // Si el token ya no vale (401) o la cuenta está bloqueada (403), avisa para cerrar la sesión
    suspend fun ejecutar(peticion: suspend HttpClient.() -> HttpResponse): HttpResponse {
        val conToken = token() != null
        val respuesta = try {
            cliente.peticion()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw ErrorSinConexion(e)
        }
        if (respuesta.status.isSuccess()) return respuesta

        val error = try {
            respuesta.body<ErrorDto>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ErrorDto(respuesta.status.value, respuesta.status.description)
        }
        if (conToken && respuesta.status == HttpStatusCode.Unauthorized) {
            alCerrarseSesion(MotivoCierreSesion.CADUCADA)
        }
        if (conToken && respuesta.status == HttpStatusCode.Forbidden && error.errores["cuenta"] == "bloqueada") {
            alCerrarseSesion(MotivoCierreSesion.BLOQUEADA)
        }
        throw ErrorApi(error.estado, error.mensaje, error.errores)
    }
}
