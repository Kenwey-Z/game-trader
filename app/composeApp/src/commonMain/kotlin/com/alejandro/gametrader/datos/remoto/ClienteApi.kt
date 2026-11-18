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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.coroutines.CoroutineContext

// Motivos por los que la API puede cerrar la sesión: el token ha caducado o el usuario está bloqueado
enum class MotivoCierreSesion { CADUCADA, BLOQUEADA }

// La API ha respondido con un error. Lleva el código HTTP, el mensaje y los errores por campo
class ErrorApi(val estado: Int, val mensaje: String, val errores: Map<String, String>) : Exception(mensaje)

// El móvil no tiene internet (ni wifi ni datos)
class ErrorSinConexion(causa: Throwable) : Exception(causa)

// Hay internet, pero el servidor de Game Trader no responde: la API está apagada (o ngrok no la encuentra)
class ErrorServidorApagado(causa: Throwable? = null) : Exception(causa)

// Cómo está la conexión con el servidor, según la última petición. La app enseña un aviso si no es CONECTADO
enum class EstadoConexion { CONECTADO, SIN_INTERNET, SERVIDOR_APAGADO }

// Cabecera que añade ngrok a sus propias respuestas de error (por ejemplo, ERR_NGROK_3200: túnel cerrado)
const val CABECERA_ERROR_NGROK = "ngrok-error-code"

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
    // Si el móvil tiene internet: con él se distingue "sin internet" de "servidor apagado"
    private val hayInternet: () -> Boolean = { true },
) {
    @PublishedApi
    internal val json = Json {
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

    private val _conexion = MutableStateFlow(EstadoConexion.CONECTADO)
    val conexion: StateFlow<EstadoConexion> = _conexion.asStateFlow()

    // Pregunta a la API si está encendida. La usa el aviso de conexión cada pocos segundos, y el botón "Reintentar"
    suspend fun comprobarConexion() {
        try {
            ejecutar { get(urlCompleta("/api/version")) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // El estado ya lo ha dejado puesto ejecutar()
        }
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

    // PUT sin cuerpo ni respuesta, por ejemplo para guardar un anuncio en favoritos
    suspend fun putSinRespuesta(ruta: String) {
        ejecutar { put(urlCompleta(ruta)) { autorizar() } }
    }

    // Sube un archivo como multipart/form-data en el campo "archivo". Los bytes se envían tal cual
    suspend inline fun <reified T> subirArchivo(ruta: String, bytes: ByteArray, nombre: String, tipo: String): T =
        enviarArchivo(ruta, bytes, nombre, tipo).leer()

    // Igual, para las subidas que no devuelven nada (por ejemplo, una portada que queda pendiente de revisar)
    suspend fun subirArchivoSinRespuesta(ruta: String, bytes: ByteArray, nombre: String, tipo: String) {
        enviarArchivo(ruta, bytes, nombre, tipo)
    }

    // Envía el archivo como multipart/form-data en el campo "archivo" y devuelve la respuesta sin leerla
    @PublishedApi
    internal suspend fun enviarArchivo(ruta: String, bytes: ByteArray, nombre: String, tipo: String): HttpResponse =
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
        }

    // Envía unos datos en JSON (en la parte [parteDatos]) y varias fotos JPEG (en las partes "fotos") en una sola
    // petición multipart, para que se guarden juntos
    suspend inline fun <reified E, reified T> postConFotos(ruta: String, parteDatos: String, datos: E, fotos: List<ByteArray>): T =
        ejecutar {
            post(urlCompleta(ruta)) {
                autorizar()
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append(parteDatos, json.encodeToString(datos), Headers.build { append(HttpHeaders.ContentType, "application/json") })
                            fotos.forEachIndexed { posicion, bytes ->
                                append(
                                    "fotos",
                                    bytes,
                                    Headers.build {
                                        append(HttpHeaders.ContentType, "image/jpeg")
                                        append(HttpHeaders.ContentDisposition, "filename=\"foto$posicion.jpg\"")
                                    },
                                )
                            }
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
            if (hayInternet()) {
                _conexion.value = EstadoConexion.SERVIDOR_APAGADO
                throw ErrorServidorApagado(e)
            }
            _conexion.value = EstadoConexion.SIN_INTERNET
            throw ErrorSinConexion(e)
        }
        // Responde ngrok en vez de la API (la API está apagada o el túnel no está abierto): lo dice esta cabecera
        if (respuesta.headers[CABECERA_ERROR_NGROK] != null) {
            _conexion.value = EstadoConexion.SERVIDOR_APAGADO
            throw ErrorServidorApagado()
        }
        _conexion.value = EstadoConexion.CONECTADO
        if (respuesta.status.isSuccess()) return respuesta

        val error = try {
            respuesta.body<ErrorDto>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Un 502, 503 o 504 que no viene de la API (sin su JSON de error) es un servidor intermedio que no la encuentra
            if (respuesta.status.value in 502..504) {
                _conexion.value = EstadoConexion.SERVIDOR_APAGADO
                throw ErrorServidorApagado()
            }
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
