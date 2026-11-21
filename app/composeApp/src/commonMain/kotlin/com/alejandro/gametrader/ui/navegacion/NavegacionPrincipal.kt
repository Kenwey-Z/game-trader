package com.alejandro.gametrader.ui.navegacion

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.alejandro.gametrader.LocalContenedor
import com.alejandro.gametrader.datos.EstadoSesion
import com.alejandro.gametrader.datos.versionInstalada
import com.alejandro.gametrader.modelo.TipoReporte
import com.alejandro.gametrader.ui.componentes.LocalAmbitoAnimado
import com.alejandro.gametrader.ui.componentes.LocalTransicionCompartida
import com.alejandro.gametrader.ui.componentes.transicionEntrada
import com.alejandro.gametrader.ui.componentes.transicionEntradaAlVolver
import com.alejandro.gametrader.ui.componentes.transicionSalida
import com.alejandro.gametrader.ui.componentes.transicionSalidaAlVolver
import com.alejandro.gametrader.ui.pantallas.actualizacion.ActualizacionViewModel
import com.alejandro.gametrader.ui.pantallas.actualizacion.DialogoActualizacion
import com.alejandro.gametrader.ui.pantallas.ajustes.PantallaAcercaDe
import com.alejandro.gametrader.ui.pantallas.ajustes.PantallaAjustes
import com.alejandro.gametrader.ui.pantallas.ajustes.PantallaCambiarContrasena
import com.alejandro.gametrader.ui.pantallas.ajustes.PantallaCambiarEmail
import com.alejandro.gametrader.ui.pantallas.amigos.PantallaAmigos
import com.alejandro.gametrader.ui.pantallas.avisos.PantallaAvisos
import com.alejandro.gametrader.ui.pantallas.biblioteca.PantallaBibliotecaUsuario
import com.alejandro.gametrader.ui.pantallas.biblioteca.PantallaElemento
import com.alejandro.gametrader.ui.pantallas.biblioteca.PantallaMiBiblioteca
import com.alejandro.gametrader.ui.pantallas.biblioteca.PantallaPerfilPublico
import com.alejandro.gametrader.ui.pantallas.buzon.BuzonDosPaneles
import com.alejandro.gametrader.ui.pantallas.buzon.PantallaBuzon
import com.alejandro.gametrader.ui.pantallas.chat.PantallaChat
import com.alejandro.gametrader.ui.pantallas.deseos.PantallaAnunciosJuego
import com.alejandro.gametrader.ui.pantallas.deseos.PantallaDeseos
import com.alejandro.gametrader.ui.pantallas.detalle.PantallaDetalle
import com.alejandro.gametrader.ui.pantallas.favoritos.PantallaFavoritos
import com.alejandro.gametrader.ui.pantallas.inicio.PantallaInicio
import com.alejandro.gametrader.ui.pantallas.perfil.PantallaEditarPerfil
import com.alejandro.gametrader.ui.pantallas.perfil.PantallaPerfil
import com.alejandro.gametrader.ui.pantallas.reportes.PantallaMisReportes
import com.alejandro.gametrader.ui.pantallas.reportes.PantallaReportar
import com.alejandro.gametrader.ui.pantallas.resenas.PantallaComentarios
import com.alejandro.gametrader.ui.pantallas.resenas.PantallaResenas
import com.alejandro.gametrader.ui.pantallas.vender.PantallaVender
import com.alejandro.gametrader.ui.plataforma.CON_RATON
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay

private const val OPACIDAD_FRANJA_ESTADO = 0.92f

// Cada cuánto se piden las notificaciones mientras la app está delante
private const val INTERVALO_NOTIFICACIONES_MS = 15_000L

// Navegación con la sesión iniciada: las 5 secciones y las pantallas secundarias. En el móvil (y en el ordenador con la
// ventana estrecha) las secciones van en el menú flotante de abajo; en el ordenador con la ventana ancha, en un menú
// lateral fijo, como en un programa de escritorio, y el Buzón se ve en dos paneles (las conversaciones y el chat)
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NavegacionPrincipal(navegador: NavHostController = rememberNavController()) {
    val estadoHaze = rememberHazeState()
    val encogimiento = remember { EncogimientoMenu() }
    val entradaActual by navegador.currentBackStackEntryAsState()
    val destino = entradaActual?.destination

    // La sección activa es la del menú cuya ruta coincide con la pantalla actual. En las pantallas
    // secundarias (detalle, formularios, ajustes) no hay ninguna, y el menú se oculta
    val seccionActual = Seccion.entries.firstOrNull { seccion ->
        destino?.hierarchy?.any { it.hasRoute(seccion.ruta::class) } == true
    }
    LaunchedEffect(destino) { encogimiento.restablecer() }

    // El menú lateral sigue visible en las pantallas secundarias, y en ellas marca la sección (o Ajustes) a la que
    // pertenecen, según la pila de pantallas
    val pila by navegador.currentBackStack.collectAsState()
    val marca = marcaDelMenu(pila)

    // Al abrir la app con una sesión guardada, se comprueba con la API que sigue valiendo. Si el token
    // ha caducado o la cuenta está bloqueada, el cliente de la API cierra la sesión y se vuelve al login
    val contenedor = LocalContenedor.current
    LaunchedEffect(Unit) { runCatching { contenedor.usuarios.miPerfil() } }

    // Favoritos de la cuenta, para pintar los corazones desde el principio. Antes se suben los que hubiera guardados en
    // el dispositivo de cuando los favoritos no estaban en el servidor. Si falla (sin conexión), se intenta la
    // próxima vez, y la pantalla Favoritos los vuelve a pedir al abrirse
    LaunchedEffect(Unit) {
        runCatching { contenedor.favoritos.subirFavoritosAntiguos() }
        runCatching { contenedor.favoritos.cargar() }
    }
    DisposableEffect(Unit) { onDispose { contenedor.favoritos.limpiar() } }

    // Al abrir la app se mira si hay una versión nueva (solo en Android). Si la hay, sale un diálogo para instalarla
    val actualizacion = viewModel { ActualizacionViewModel(contenedor.actualizaciones) }
    val estadoActualizacion by actualizacion.estado.collectAsStateWithLifecycle()
    val hayActualizaciones = remember { versionInstalada() != null }
    LaunchedEffect(Unit) { if (hayActualizaciones) actualizacion.buscar() }

    // Notificaciones dentro de la app: los números del menú y de las pestañas se piden cada pocos segundos
    // mientras la app está delante, y también al cambiar de pantalla (por ejemplo, al salir de un chat ya leído)
    val avisos by contenedor.notificaciones.actuales.collectAsStateWithLifecycle()
    val cicloDeVida = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(cicloDeVida) {
        cicloDeVida.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                contenedor.notificaciones.actualizar()
                delay(INTERVALO_NOTIFICACIONES_MS)
            }
        }
    }
    LaunchedEffect(destino) { contenedor.notificaciones.actualizar() }
    // Al cerrar sesión, los números no pasan a la siguiente cuenta
    DisposableEffect(Unit) { onDispose { contenedor.notificaciones.limpiar() } }

    val usuario = (contenedor.sesion.estado.collectAsStateWithLifecycle().value as? EstadoSesion.Iniciada)?.usuario
    val contadores = mapOf(Seccion.BUZON to avisos.buzon, Seccion.PERFIL to avisos.perfil)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val lateral = CON_RATON && maxWidth >= ANCHO_PARA_MENU_LATERAL
        CompositionLocalProvider(LocalMenuLateral provides lateral) {
            if (lateral) {
                MenuLateral(
                    seccionActual = marca.seccion,
                    usuario = usuario,
                    contadores = contadores,
                    enAjustes = marca.ajustes,
                    alPulsar = { seccion -> navegador.irASeccion(seccion) },
                    alAbrirAjustes = { navegador.irAAjustes() },
                    alAbrirMiPerfil = { navegador.irASeccion(Seccion.PERFIL) },
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(start = if (lateral) ANCHO_MENU_LATERAL else 0.dp)
                    .background(MaterialTheme.colorScheme.background)
                    .nestedScroll(encogimiento),
            ) {
                // Toda la pantalla es la fuente del desenfoque que se ve a través del menú. Con el menú lateral, el
                // contenido no se estira de borde a borde en un monitor muy ancho. Alrededor de todas las pantallas va
                // el ámbito de la foto que "vuela" de la tarjeta al detalle
                SharedTransitionLayout(
                    Modifier
                        .align(Alignment.TopCenter)
                        .then(if (lateral) Modifier.widthIn(max = ANCHO_MAXIMO_CON_MENU_LATERAL) else Modifier)
                        .fillMaxSize()
                        .hazeSource(estadoHaze),
                ) {
                    CompositionLocalProvider(LocalTransicionCompartida provides this) {
                        NavHost(
                            navController = navegador,
                            startDestination = RutaInicio,
                            modifier = Modifier.fillMaxSize(),
                            enterTransition = { transicionEntrada(entreSecciones()) },
                            exitTransition = { transicionSalida(entreSecciones()) },
                            popEnterTransition = { transicionEntradaAlVolver(entreSecciones()) },
                            popExitTransition = { transicionSalidaAlVolver(entreSecciones()) },
                        ) {
                            pantalla<RutaInicio> {
                                PantallaInicio(
                                    alAbrirAnuncio = { navegador.abrir(RutaDetalle(it)) },
                                    alAbrirPerfil = { navegador.abrir(RutaPerfilPublico(it)) },
                                    alAbrirComentarios = { navegador.abrir(RutaComentarios(it)) },
                                )
                            }
                            pantalla<RutaFavoritos> { PantallaFavoritos(alAbrirAnuncio = { navegador.abrir(RutaDetalle(it)) }) }
                            pantalla<RutaVender> {
                                PantallaVender(anuncioId = null, alGuardar = { id -> navegador.abrir(RutaDetalle(id)) })
                            }
                            pantalla<RutaBuzon> {
                                if (lateral) {
                                    BuzonDosPaneles(
                                        alAbrirAnuncio = { navegador.abrir(RutaDetalle(it)) },
                                        alAbrirPerfil = { navegador.abrir(RutaPerfilPublico(it)) },
                                    )
                                } else {
                                    PantallaBuzon(
                                        alAbrirAnuncio = { navegador.abrir(RutaDetalle(it)) },
                                        alAbrirChat = { id, nombre -> navegador.abrir(RutaChat(id, nombre)) },
                                    )
                                }
                            }
                            pantalla<RutaPerfil> {
                                PantallaPerfil(
                                    alEditarPerfil = { navegador.abrir(RutaEditarPerfil) },
                                    alAbrirAjustes = { navegador.abrir(RutaAjustes) },
                                    alAbrirAnuncio = { navegador.abrir(RutaDetalle(it)) },
                                    alEditarAnuncio = { navegador.abrir(RutaEditarAnuncio(it)) },
                                    alAbrirMiBiblioteca = { navegador.abrir(RutaMiBiblioteca) },
                                    alAbrirAmigos = { navegador.abrir(RutaAmigos) },
                                    alAbrirResenas = { id, nombre -> navegador.abrir(RutaResenas(id, nombre)) },
                                    alAbrirDeseos = { id, nombre -> navegador.abrir(RutaDeseos(id, nombre)) },
                                    alAbrirPerfil = { navegador.abrir(RutaPerfilPublico(it)) },
                                    alAbrirAvisos = { navegador.abrir(RutaAvisos) },
                                    alAbrirReportes = { navegador.abrir(RutaMisReportes) },
                                )
                            }
                            pantalla<RutaAjustes> {
                                PantallaAjustes(
                                    alVolver = { navegador.popBackStack() },
                                    alBuscarActualizaciones = if (hayActualizaciones) ({ actualizacion.buscar(aMano = true) }) else null,
                                    alCambiarContrasena = { navegador.abrir(RutaCambiarContrasena) },
                                    alCambiarEmail = { navegador.abrir(RutaCambiarEmail) },
                                    alAcercaDe = { navegador.abrir(RutaAcercaDe) },
                                )
                            }
                            pantalla<RutaAcercaDe> { PantallaAcercaDe(alVolver = { navegador.popBackStack() }) }
                            pantalla<RutaEditarPerfil> { PantallaEditarPerfil(alVolver = { navegador.popBackStack() }) }
                            pantalla<RutaCambiarContrasena> { PantallaCambiarContrasena(alVolver = { navegador.popBackStack() }) }
                            pantalla<RutaCambiarEmail> { PantallaCambiarEmail(alVolver = { navegador.popBackStack() }) }
                            pantalla<RutaAvisos> {
                                PantallaAvisos(
                                    alVolver = { navegador.popBackStack() },
                                    alAbrirAnuncio = { navegador.abrir(RutaDetalle(it)) },
                                    alAbrirReportes = { navegador.abrir(RutaMisReportes) },
                                    alAbrirBiblioteca = { id, nombre -> navegador.abrir(RutaBibliotecaUsuario(id, nombre)) },
                                )
                            }
                            pantalla<RutaMisReportes> {
                                PantallaMisReportes(
                                    alVolver = { navegador.popBackStack() },
                                    alReportarApp = { navegador.abrir(RutaReportar(TipoReporte.APP.name)) },
                                )
                            }
                            pantalla<RutaReportar> { entrada ->
                                val ruta = entrada.toRoute<RutaReportar>()
                                PantallaReportar(
                                    tipo = TipoReporte.valueOf(ruta.tipo),
                                    anuncioId = ruta.anuncioId,
                                    usuarioId = ruta.usuarioId,
                                    alVolver = { navegador.popBackStack() },
                                    // Sin dejar el formulario detrás: al volver de "Mis reportes" se vuelve a donde se reportó
                                    alVerMisReportes = { navegador.navigate(RutaMisReportes) { popUpTo<RutaReportar> { inclusive = true } } },
                                )
                            }
                            pantalla<RutaDetalle> { entrada ->
                                val ruta = entrada.toRoute<RutaDetalle>()
                                PantallaDetalle(
                                    anuncioId = ruta.anuncioId,
                                    alVolver = { navegador.popBackStack() },
                                    alEditar = { navegador.abrir(RutaEditarAnuncio(it)) },
                                    alAbrirVendedor = { navegador.abrir(RutaPerfilPublico(it)) },
                                    alAbrirChat = { id, nombre -> navegador.abrir(RutaChat(id, nombre)) },
                                    alReportar = { navegador.abrir(RutaReportar(TipoReporte.ANUNCIO.name, anuncioId = it)) },
                                )
                            }
                            pantalla<RutaMiBiblioteca> {
                                PantallaMiBiblioteca(
                                    alVolver = { navegador.popBackStack() },
                                    alAnadir = { navegador.abrir(RutaNuevoElemento) },
                                    alEditar = { navegador.abrir(RutaEditarElemento(it)) },
                                    alPonerALaVenta = { navegador.abrir(RutaVenderDesdeBiblioteca(it)) },
                                )
                            }
                            pantalla<RutaNuevoElemento> { PantallaElemento(elementoId = null, alVolver = { navegador.popBackStack() }) }
                            pantalla<RutaEditarElemento> { entrada ->
                                PantallaElemento(elementoId = entrada.toRoute<RutaEditarElemento>().elementoId, alVolver = { navegador.popBackStack() })
                            }
                            // Al publicar desde la biblioteca se abre el detalle del anuncio nuevo en lugar del formulario
                            pantalla<RutaVenderDesdeBiblioteca> { entrada ->
                                PantallaVender(
                                    anuncioId = null,
                                    elementoBibliotecaId = entrada.toRoute<RutaVenderDesdeBiblioteca>().elementoId,
                                    alGuardar = { id ->
                                        navegador.popBackStack()
                                        navegador.abrir(RutaDetalle(id))
                                    },
                                    alVolver = { navegador.popBackStack() },
                                )
                            }
                            pantalla<RutaPerfilPublico> { entrada ->
                                PantallaPerfilPublico(
                                    usuarioId = entrada.toRoute<RutaPerfilPublico>().usuarioId,
                                    alVolver = { navegador.popBackStack() },
                                    alAbrirAnuncio = { navegador.abrir(RutaDetalle(it)) },
                                    alAbrirChat = { id, nombre -> navegador.abrir(RutaChat(id, nombre)) },
                                    alAbrirBiblioteca = { id, nombre -> navegador.abrir(RutaBibliotecaUsuario(id, nombre)) },
                                    alAbrirResenas = { id, nombre -> navegador.abrir(RutaResenas(id, nombre)) },
                                    alAbrirDeseos = { id, nombre -> navegador.abrir(RutaDeseos(id, nombre)) },
                                    alAbrirPerfil = { navegador.abrir(RutaPerfilPublico(it)) },
                                    alReportar = { navegador.abrir(RutaReportar(TipoReporte.USUARIO.name, usuarioId = it)) },
                                )
                            }
                            pantalla<RutaBibliotecaUsuario> { entrada ->
                                val ruta = entrada.toRoute<RutaBibliotecaUsuario>()
                                PantallaBibliotecaUsuario(ruta.usuarioId, ruta.nombre, alVolver = { navegador.popBackStack() })
                            }
                            pantalla<RutaResenas> { entrada ->
                                val ruta = entrada.toRoute<RutaResenas>()
                                PantallaResenas(
                                    usuarioId = ruta.usuarioId,
                                    nombre = ruta.nombre,
                                    alVolver = { navegador.popBackStack() },
                                    alAbrirComentarios = { navegador.abrir(RutaComentarios(it)) },
                                )
                            }
                            pantalla<RutaComentarios> { entrada ->
                                PantallaComentarios(
                                    resenaId = entrada.toRoute<RutaComentarios>().resenaId,
                                    alVolver = { navegador.popBackStack() },
                                    alAbrirPerfil = { navegador.abrir(RutaPerfilPublico(it)) },
                                )
                            }
                            pantalla<RutaDeseos> { entrada ->
                                val ruta = entrada.toRoute<RutaDeseos>()
                                PantallaDeseos(
                                    usuarioId = ruta.usuarioId,
                                    nombre = ruta.nombre,
                                    alVolver = { navegador.popBackStack() },
                                    alVerAnuncios = { deseo -> navegador.abrir(RutaAnunciosJuego(deseo)) },
                                )
                            }
                            pantalla<RutaAnunciosJuego> { entrada ->
                                val ruta = entrada.toRoute<RutaAnunciosJuego>()
                                PantallaAnunciosJuego(
                                    titulo = ruta.titulo,
                                    plataformaId = ruta.plataformaId,
                                    condiciones = ruta.condiciones(),
                                    alVolver = { navegador.popBackStack() },
                                    alAbrirAnuncio = { navegador.abrir(RutaDetalle(it)) },
                                )
                            }
                            pantalla<RutaAmigos> {
                                PantallaAmigos(
                                    alVolver = { navegador.popBackStack() },
                                    alAbrirPerfil = { navegador.abrir(RutaPerfilPublico(it)) },
                                    alAbrirChat = { id, nombre -> navegador.abrir(RutaChat(id, nombre)) },
                                )
                            }
                            pantalla<RutaChat> { entrada ->
                                val ruta = entrada.toRoute<RutaChat>()
                                PantallaChat(
                                    usuarioId = ruta.usuarioId,
                                    nombre = ruta.nombre,
                                    alVolver = { navegador.popBackStack() },
                                    alAbrirPerfil = { navegador.abrir(RutaPerfilPublico(it)) },
                                )
                            }
                            pantalla<RutaEditarAnuncio> { entrada ->
                                val ruta = entrada.toRoute<RutaEditarAnuncio>()
                                PantallaVender(
                                    anuncioId = ruta.anuncioId,
                                    alGuardar = { navegador.popBackStack() },
                                    alVolver = { navegador.popBackStack() },
                                )
                            }
                        }
                    }
                }

                // Franja bajo la barra de estado: el contenido pasa por debajo sin mezclarse con la hora y los iconos
                Box(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(MaterialTheme.colorScheme.background.copy(alpha = OPACIDAD_FRANJA_ESTADO)),
                )

                AnimatedVisibility(
                    visible = !lateral && seccionActual != null,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    MenuFlotante(
                        seccionActual = seccionActual,
                        estadoHaze = estadoHaze,
                        encogido = encogimiento.encogido,
                        contadores = contadores,
                        alPulsar = { seccion -> navegador.irASeccion(seccion) },
                    )
                }
            }
        }
    }

    if (estadoActualizacion.dialogoVisible) {
        DialogoActualizacion(estadoActualizacion, actualizacion::actualizar, actualizacion::cerrar)
    }
}

// Ancho máximo de las pantallas al lado del menú lateral, para que en un monitor muy ancho no se estiren de borde a borde
private val ANCHO_MAXIMO_CON_MENU_LATERAL = 1400.dp

// Si el cambio es entre dos secciones del menú (y no hacia o desde una pantalla secundaria): entonces es un fundido
private fun AnimatedContentTransitionScope<NavBackStackEntry>.entreSecciones(): Boolean =
    initialState.destination.esSeccion() && targetState.destination.esSeccion()

private fun NavDestination.esSeccion(): Boolean =
    Seccion.entries.any { seccion -> hierarchy.any { it.hasRoute(seccion.ruta::class) } }

// Una pantalla de la navegación que deja su ámbito de animación a lo que tiene dentro (lo usa la foto compartida)
private inline fun <reified T : Any> NavGraphBuilder.pantalla(
    noinline contenido: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    composable<T> { entrada ->
        CompositionLocalProvider(LocalAmbitoAnimado provides this) { contenido(entrada) }
    }
}
