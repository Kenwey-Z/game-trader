package com.alejandro.gametrader.ui.navegacion

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.alejandro.gametrader.modelo.Completitud
import com.alejandro.gametrader.modelo.CondicionesDeseo
import com.alejandro.gametrader.modelo.Deseo
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.nav_buzon
import com.alejandro.gametrader.recursos.nav_favoritos
import com.alejandro.gametrader.recursos.nav_inicio
import com.alejandro.gametrader.recursos.nav_perfil
import com.alejandro.gametrader.recursos.nav_vender
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource

// Rutas tipadas de la navegación: cada pantalla es un objeto o una clase con sus parámetros

@Serializable object RutaInicio
@Serializable object RutaFavoritos
@Serializable object RutaVender
@Serializable object RutaBuzon
@Serializable object RutaPerfil

// Pantallas sin sesión
@Serializable object RutaLogin
@Serializable object RutaRegistro
@Serializable data class RutaConfirmarEmail(val email: String)

// Pantallas secundarias: ocupan toda la vista y no muestran el menú flotante
@Serializable object RutaAjustes
@Serializable object RutaAcercaDe
@Serializable object RutaEditarPerfil
@Serializable object RutaCambiarContrasena
@Serializable object RutaCambiarEmail
@Serializable object RutaAvisos
@Serializable object RutaMisReportes
// El tipo va como texto (el nombre de TipoReporte): la navegación solo sabe pasar enums en Android, y en iOS y
// en el ordenador la app se caía al montar las rutas
@Serializable data class RutaReportar(val tipo: String, val anuncioId: Long? = null, val usuarioId: Long? = null)
@Serializable data class RutaDetalle(val anuncioId: Long)
@Serializable data class RutaEditarAnuncio(val anuncioId: Long)
@Serializable object RutaMiBiblioteca
@Serializable object RutaNuevoElemento
@Serializable data class RutaEditarElemento(val elementoId: Long)
@Serializable data class RutaVenderDesdeBiblioteca(val elementoId: Long)
@Serializable data class RutaPerfilPublico(val usuarioId: Long)
@Serializable object RutaAmigos
// El nombre va en la ruta para ponerlo en la barra del chat sin esperar a la API
@Serializable data class RutaChat(val usuarioId: Long, val nombre: String)
// Igual que en el chat, el nombre del usuario va en la ruta para el título de la barra
@Serializable data class RutaBibliotecaUsuario(val usuarioId: Long, val nombre: String)
@Serializable data class RutaResenas(val usuarioId: Long, val nombre: String)
@Serializable data class RutaComentarios(val resenaId: Long)
@Serializable data class RutaDeseos(val usuarioId: Long, val nombre: String)
// Anuncios de un juego de la lista de deseos que cumplen sus condiciones. Las condiciones viajan como texto (los nombres
// de los enums y el precio) porque la navegación no admite Double
@Serializable
data class RutaAnunciosJuego(
    val titulo: String,
    val plataformaId: Long,
    val region: String? = null,
    val completitudMinima: String? = null,
    val precioMaximo: String? = null,
) {
    constructor(deseo: Deseo) : this(
        deseo.titulo,
        deseo.plataformaId,
        deseo.region?.name,
        deseo.completitudMinima?.name,
        deseo.precioMaximo?.toString(),
    )

    fun condiciones() = CondicionesDeseo(
        region = region?.let { nombre -> RegionJuego.entries.firstOrNull { it.name == nombre } },
        completitudMinima = completitudMinima?.let { nombre -> Completitud.entries.firstOrNull { it.name == nombre } },
        precioMaximo = precioMaximo?.toDoubleOrNull(),
    )
}

// Las 5 secciones del menú flotante. El icono relleno es el de la sección activa y el de contorno el resto
enum class Seccion(
    val ruta: Any,
    val titulo: StringResource,
    val iconoActivo: ImageVector,
    val iconoInactivo: ImageVector,
) {
    INICIO(RutaInicio, Res.string.nav_inicio, Icons.Filled.Home, Icons.Outlined.Home),
    FAVORITOS(RutaFavoritos, Res.string.nav_favoritos, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    VENDER(RutaVender, Res.string.nav_vender, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    BUZON(RutaBuzon, Res.string.nav_buzon, Icons.Filled.Inbox, Icons.Outlined.Inbox),
    PERFIL(RutaPerfil, Res.string.nav_perfil, Icons.Filled.Person, Icons.Outlined.Person),
}
