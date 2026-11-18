package com.alejandro.gametrader.datos

import com.alejandro.gametrader.datos.local.CLAVE_FAVORITOS_POR_SUBIR
import com.alejandro.gametrader.datos.local.Preferencia
import com.alejandro.gametrader.datos.local.PreferenciaDao
import com.alejandro.gametrader.modelo.FiltrosCatalogo
import com.alejandro.gametrader.modelo.Usuario
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

enum class Tema { SISTEMA, CLARO, OSCURO }

enum class Idioma { SISTEMA, CASTELLANO, GALLEGO }

// Todas las preferencias de la app, ya leídas de la base de datos local
data class Preferencias(
    val urlServidor: String = URL_SERVIDOR_POR_DEFECTO,
    val usuarioConexion: String = "",
    val contrasenaConexion: String = "",
    val tema: Tema = Tema.SISTEMA,
    val idioma: Idioma = Idioma.SISTEMA,
    val token: String? = null,
    val usuario: Usuario? = null,
    val filtros: FiltrosCatalogo = FiltrosCatalogo(),
    // Las últimas búsquedas del catálogo, la más reciente primero
    val busquedasRecientes: List<String> = emptyList(),
    // Ids de los favoritos que había en el dispositivo antes de pasar al servidor, pendientes de subir a la cuenta
    val favoritosPorSubir: List<Long> = emptyList(),
)

// Lee y guarda las preferencias en la tabla preferencia de Room, como parejas clave-valor. Lo sensible
// (el token de la sesión y la contraseña de la conexión) no va en Room sino en el almacén seguro
class PreferenciasRepository(
    private val dao: PreferenciaDao,
    private val almacenSeguro: AlmacenSeguro,
    ambito: CoroutineScope,
) {
    private val json = Json { ignoreUnknownKeys = true }

    // Vale null mientras se leen de la base de datos, al arrancar la app
    val preferencias: StateFlow<Preferencias?> = dao.observarTodas()
        .map { lista -> aPreferencias(lista.associate { it.clave to it.valor }) }
        .stateIn(ambito, SharingStarted.Eagerly, null)

    // Valor actual, para quien lo necesita sin esperar (por ejemplo, el cliente de la API)
    val actuales: Preferencias get() = preferencias.value ?: Preferencias()

    init {
        // Las versiones anteriores de la app guardaban el token y la contraseña en Room, sin cifrar.
        // Si quedan ahí, se pasan una vez al almacén seguro y se borran de Room
        ambito.launch {
            val antiguas = dao.observarTodas().first().associate { it.clave to it.valor }
            val sensibles = listOf(CLAVE_TOKEN, CLAVE_CONTRASENA_CONEXION).filter { it in antiguas }
            sensibles.forEach { clave -> almacenSeguro.guardar(clave, antiguas[clave]) }
            if (sensibles.isNotEmpty()) dao.borrar(sensibles)
        }
    }

    suspend fun guardarConexion(url: String, usuario: String, contrasena: String) {
        guardar(CLAVE_URL, url.trim())
        almacenSeguro.guardar(CLAVE_CONTRASENA_CONEXION, contrasena.ifEmpty { null })
        guardar(CLAVE_USUARIO_CONEXION, usuario.trim())
    }

    suspend fun restablecerConexion() {
        almacenSeguro.guardar(CLAVE_CONTRASENA_CONEXION, null)
        dao.borrar(listOf(CLAVE_URL, CLAVE_USUARIO_CONEXION, CLAVE_CONTRASENA_CONEXION))
    }

    suspend fun guardarTema(tema: Tema) = guardar(CLAVE_TEMA, tema.name)

    suspend fun guardarIdioma(idioma: Idioma) = guardar(CLAVE_IDIOMA, idioma.name)

    // Los últimos filtros del catálogo se guardan para que la próxima vez se abra con ellos
    suspend fun guardarFiltros(filtros: FiltrosCatalogo) = guardar(CLAVE_FILTROS, json.encodeToString(filtros))

    suspend fun guardarBusquedas(busquedas: List<String>) = guardar(CLAVE_BUSQUEDAS, json.encodeToString(busquedas))

    suspend fun guardarSesion(token: String, usuario: Usuario) {
        almacenSeguro.guardar(CLAVE_TOKEN, token)
        guardarUsuario(usuario)
    }

    suspend fun guardarUsuario(usuario: Usuario) = guardar(CLAVE_USUARIO, json.encodeToString(usuario))

    // Los favoritos pendientes de subir también se borran: si entra otra persona, no se suben a su cuenta
    suspend fun borrarSesion() {
        almacenSeguro.guardar(CLAVE_TOKEN, null)
        dao.borrar(listOf(CLAVE_TOKEN, CLAVE_USUARIO, CLAVE_BUSQUEDAS, CLAVE_FAVORITOS_POR_SUBIR))
    }

    suspend fun borrarFavoritosPorSubir() = dao.borrar(listOf(CLAVE_FAVORITOS_POR_SUBIR))

    private suspend fun guardar(clave: String, valor: String) = dao.guardar(Preferencia(clave, valor))

    // Si una preferencia no está guardada o no se puede leer, se usa su valor por defecto
    private fun aPreferencias(valores: Map<String, String>): Preferencias {
        val porDefecto = Preferencias()
        return Preferencias(
            urlServidor = valores[CLAVE_URL]?.takeIf { it.isNotBlank() } ?: porDefecto.urlServidor,
            usuarioConexion = valores[CLAVE_USUARIO_CONEXION] ?: porDefecto.usuarioConexion,
            contrasenaConexion = almacenSeguro.leer(CLAVE_CONTRASENA_CONEXION) ?: porDefecto.contrasenaConexion,
            tema = valores[CLAVE_TEMA]?.let { valor -> Tema.entries.firstOrNull { it.name == valor } } ?: porDefecto.tema,
            idioma = valores[CLAVE_IDIOMA]?.let { valor -> Idioma.entries.firstOrNull { it.name == valor } }
                ?: porDefecto.idioma,
            // Sin usuario guardado no hay sesión, aunque quedara un token
            token = valores[CLAVE_USUARIO]?.let { almacenSeguro.leer(CLAVE_TOKEN) },
            usuario = valores[CLAVE_USUARIO]?.let { runCatching { json.decodeFromString<Usuario>(it) }.getOrNull() },
            filtros = valores[CLAVE_FILTROS]?.let { runCatching { json.decodeFromString<FiltrosCatalogo>(it) }.getOrNull() }
                ?: porDefecto.filtros,
            busquedasRecientes = valores[CLAVE_BUSQUEDAS]?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrNull() }
                ?: porDefecto.busquedasRecientes,
            favoritosPorSubir = valores[CLAVE_FAVORITOS_POR_SUBIR]?.split(",")?.mapNotNull { it.trim().toLongOrNull() }
                ?: porDefecto.favoritosPorSubir,
        )
    }

    private companion object {
        const val CLAVE_URL = "url_servidor"
        const val CLAVE_USUARIO_CONEXION = "usuario_conexion"
        const val CLAVE_CONTRASENA_CONEXION = "contrasena_conexion"
        const val CLAVE_TEMA = "tema"
        const val CLAVE_IDIOMA = "idioma"
        const val CLAVE_TOKEN = "token"
        const val CLAVE_USUARIO = "usuario"
        const val CLAVE_FILTROS = "filtros_catalogo"
        const val CLAVE_BUSQUEDAS = "busquedas_recientes"
    }
}
