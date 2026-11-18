package com.alejandro.gametrader

import androidx.compose.runtime.staticCompositionLocalOf
import com.alejandro.gametrader.datos.ActualizacionRepository
import com.alejandro.gametrader.datos.AlmacenSeguro
import com.alejandro.gametrader.datos.AmigoRepository
import com.alejandro.gametrader.datos.AnuncioRepository
import com.alejandro.gametrader.datos.AvisoRepository
import com.alejandro.gametrader.datos.ReporteRepository
import com.alejandro.gametrader.datos.BibliotecaRepository
import com.alejandro.gametrader.datos.CatalogoRepository
import com.alejandro.gametrader.datos.ChatRepository
import com.alejandro.gametrader.datos.DeseoRepository
import com.alejandro.gametrader.datos.FavoritoRepository
import com.alejandro.gametrader.datos.NotificacionRepository
import com.alejandro.gametrader.datos.OfertaRepository
import com.alejandro.gametrader.datos.PreferenciasRepository
import com.alejandro.gametrader.datos.ResenaRepository
import com.alejandro.gametrader.datos.SesionRepository
import com.alejandro.gametrader.datos.UsuarioRepository
import com.alejandro.gametrader.datos.constructorBaseDatos
import com.alejandro.gametrader.datos.local.MIGRACION_2_A_3
import com.alejandro.gametrader.datos.crearAlmacenSeguro
import com.alejandro.gametrader.datos.crearMotorHttp
import com.alejandro.gametrader.datos.hayInternet
import com.alejandro.gametrader.datos.local.BaseDatosLocal
import com.alejandro.gametrader.datos.remoto.ClienteApi
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

// Crea una sola vez el cliente de la API, la base de datos local y los repositorios, y los reparte
// a las pantallas. Hace a mano lo que haría un framework de inyección de dependencias
class ContenedorApp(
    baseDatos: BaseDatosLocal,
    motorHttp: HttpClientEngine,
    almacenSeguro: AlmacenSeguro,
) {
    // Ámbito de las tareas que viven tanto como la app (por ejemplo, leer las preferencias)
    private val ambito = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val preferencias: PreferenciasRepository = PreferenciasRepository(baseDatos.preferenciaDao(), almacenSeguro, ambito)

    val api: ClienteApi = ClienteApi(
        motor = motorHttp,
        urlServidor = { preferencias.actuales.urlServidor },
        token = { preferencias.actuales.token },
        alCerrarseSesion = { motivo -> ambito.launch { sesion.cerrarSesion(motivo) } },
        hayInternet = ::hayInternet,
    )

    val sesion: SesionRepository = SesionRepository(api, preferencias, ambito)
    val usuarios: UsuarioRepository = UsuarioRepository(api, preferencias)
    val anuncios: AnuncioRepository = AnuncioRepository(api)
    val favoritos: FavoritoRepository = FavoritoRepository(api, preferencias)
    val ofertas: OfertaRepository = OfertaRepository(api)
    val bibliotecas: BibliotecaRepository = BibliotecaRepository(api)
    val amigos: AmigoRepository = AmigoRepository(api)
    val chat: ChatRepository = ChatRepository(api)
    val resenas: ResenaRepository = ResenaRepository(api)
    val deseos: DeseoRepository = DeseoRepository(api)
    val actualizaciones: ActualizacionRepository = ActualizacionRepository(api)
    val notificaciones: NotificacionRepository = NotificacionRepository(api)
    val avisos: AvisoRepository = AvisoRepository(api)
    val reportes: ReporteRepository = ReporteRepository(api)
    val catalogo: CatalogoRepository = CatalogoRepository(api)

    companion object {
        // Contenedor de la app real: base de datos SQLite incluida y el motor HTTP de cada plataforma
        fun crear(): ContenedorApp {
            val baseDatos = constructorBaseDatos()
                .addMigrations(MIGRACION_2_A_3)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .build()
            return ContenedorApp(baseDatos, crearMotorHttp(), crearAlmacenSeguro())
        }
    }
}

// Da acceso al contenedor desde cualquier pantalla, sin pasarlo de una a otra
val LocalContenedor = staticCompositionLocalOf<ContenedorApp> { error("Falta el ContenedorApp") }
