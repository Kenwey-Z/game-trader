package com.alejandro.gametrader

import kotlinx.coroutines.flow.update
import com.alejandro.gametrader.datos.AlmacenSeguro
import com.alejandro.gametrader.datos.PreferenciasRepository
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.local.Favorito
import com.alejandro.gametrader.datos.local.FavoritoDao
import com.alejandro.gametrader.datos.local.Preferencia
import com.alejandro.gametrader.datos.local.PreferenciaDao
import com.alejandro.gametrader.datos.remoto.ClienteApi
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.EmptyCoroutineContext

// Piezas falsas para las pruebas: sustituyen a la base de datos Room y a la API real

class PreferenciaDaoFalso : PreferenciaDao {
    val datos = MutableStateFlow<Map<String, String>>(emptyMap())
    override fun observarTodas(): Flow<List<Preferencia>> = datos.map { mapa -> mapa.map { Preferencia(it.key, it.value) } }
    override suspend fun guardar(preferencia: Preferencia) {
        datos.value = datos.value + (preferencia.clave to preferencia.valor)
    }
    override suspend fun borrar(claves: List<String>) {
        datos.value = datos.value - claves.toSet()
    }
}

class FavoritoDaoFalso : FavoritoDao {
    val datos = MutableStateFlow<List<Favorito>>(emptyList())
    override fun observarTodos(): Flow<List<Favorito>> = datos
    override suspend fun guardar(favorito: Favorito) {
        datos.value = datos.value.filter { it.anuncioId != favorito.anuncioId } + favorito
    }
    override suspend fun borrar(anuncioId: Long) {
        datos.value = datos.value.filter { it.anuncioId != anuncioId }
    }
    override suspend fun borrarTodos() {
        datos.value = emptyList()
    }
}

// Almacén seguro en memoria: en las pruebas no hay Android Keystore ni llavero de iOS
class AlmacenSeguroFalso : AlmacenSeguro {
    val datos = mutableMapOf<String, String>()
    override fun leer(clave: String): String? = datos[clave]
    override fun guardar(clave: String, valor: String?) {
        if (valor == null) datos.remove(clave) else datos[clave] = valor
    }
}

// Respuesta JSON de la API falsa
fun MockRequestHandleScope.json(cuerpo: String, estado: HttpStatusCode = HttpStatusCode.OK): HttpResponseData =
    respond(cuerpo, estado, headersOf(HttpHeaders.ContentType, "application/json"))

// Repositorios reales conectados a una API falsa, que responde con lo que diga [responder].
// Guarda las peticiones recibidas para comprobar qué se ha enviado
class EntornoPrueba(
    ambito: CoroutineScope,
    // Si el móvil "tiene internet": con false, un fallo de conexión es "sin internet" y no "servidor apagado"
    hayInternet: Boolean = true,
    responder: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
) {
    // Las peticiones llegan desde los hilos de la API falsa mientras la prueba las lee: se guardan en una lista
    // inmutable que se sustituye entera (update es atómico), y cada lectura ve una copia fija
    private val recibidas = MutableStateFlow<List<HttpRequestData>>(emptyList())
    val peticiones: List<HttpRequestData> get() = recibidas.value
    val favoritoDao = FavoritoDaoFalso()
    val almacenSeguro = AlmacenSeguroFalso()
    val preferencias = PreferenciasRepository(PreferenciaDaoFalso(), almacenSeguro, ambito)
    val api = ClienteApi(
        motor = MockEngine { peticion ->
            recibidas.update { it + peticion }
            responder(peticion)
        },
        urlServidor = { "http://servidor" },
        token = { preferencias.actuales.token },
        alCerrarseSesion = {},
        contextoLectura = EmptyCoroutineContext,
        hayInternet = { hayInternet },
    )
    val sesion = SesionRepository(api, preferencias, favoritoDao, ambito)
}

const val USUARIO_JSON = """{"id":2,"nombre":"Laura Pérez","email":"laura@test.com","ciudad":"A Coruña","rol":"USUARIO"}"""
const val AUTH_JSON = """{"token":"token-de-prueba","usuario":$USUARIO_JSON}"""

// Espera (como mucho 5 segundos) a que se cumpla una condición. La API falsa de Ktor responde en
// sus propios hilos, así que las pruebas esperan al resultado en vez de suponer cuándo llega
suspend fun esperarA(condicion: () -> Boolean) = withContext(Dispatchers.Default) {
    withTimeout(5_000) { while (!condicion()) delay(10) }
}
