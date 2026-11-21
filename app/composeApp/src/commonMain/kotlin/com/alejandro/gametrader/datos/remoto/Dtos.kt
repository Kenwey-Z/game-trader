package com.alejandro.gametrader.datos.remoto

import com.alejandro.gametrader.modelo.CategoriaReporte
import com.alejandro.gametrader.modelo.Completitud
import com.alejandro.gametrader.modelo.EstadoAnuncio
import com.alejandro.gametrader.modelo.EstadoConservacion
import com.alejandro.gametrader.modelo.RegionJuego
import com.alejandro.gametrader.modelo.TipoProducto
import com.alejandro.gametrader.modelo.TipoReporte
import com.alejandro.gametrader.modelo.Usuario
import kotlinx.serialization.Serializable

// Lo que se envía a la API y lo que devuelve, con los mismos nombres de campo que el JSON

@Serializable
data class ErrorDto(
    val estado: Int,
    val mensaje: String,
    val errores: Map<String, String> = emptyMap(),
)

@Serializable
data class LoginPeticion(val email: String, val contrasena: String)

@Serializable
data class CancelarReservaPeticion(val motivo: String?)

// Si un nombre de usuario está libre
@Serializable
data class DisponibleDto(val disponible: Boolean)

// Registro: la API devuelve solo el email, porque hasta confirmarlo con el código no hay sesión
@Serializable
data class RegistroRespuesta(val email: String)

@Serializable
data class ConfirmarEmailPeticion(val email: String, val codigo: String)

@Serializable
data class ReenviarCodigoPeticion(val email: String)

@Serializable
data class CambioContrasenaPeticion(val contrasenaActual: String, val contrasenaNueva: String)

@Serializable
data class CambioEmailPeticion(val emailNuevo: String, val contrasenaActual: String)

@Serializable
data class ConfirmarCambioEmailPeticion(val codigo: String)

@Serializable
data class RegistroPeticion(
    val nombre: String,
    val nombreUsuario: String,
    val email: String,
    val contrasena: String,
    val ciudad: String?,
)

@Serializable
data class PerfilPeticion(
    val nombre: String,
    val ciudad: String?,
    // Si es null, la API no lo cambia
    val nombreUsuario: String? = null,
    // Interruptor de Ajustes; si es null, la API no lo cambia
    val aceptaOfertasBiblioteca: Boolean? = null,
)

@Serializable
data class AuthDto(val token: String, val usuario: Usuario)

// Datos de un anuncio al publicarlo o editarlo
@Serializable
data class AnuncioPeticion(
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val modeloId: Long?,
    val descripcion: String?,
    val precio: Double,
    val conservacion: EstadoConservacion,
    val incluyeCaja: Boolean,
    val incluyeManual: Boolean,
    // Juego del catálogo elegido en el buscador, o null si el título se escribió a mano
    val juegoId: Long? = null,
    val region: RegionJuego? = null,
    val incluyeInsertos: Boolean = false,
)

@Serializable
data class CambioEstadoPeticion(val estado: EstadoAnuncio)

@Serializable
data class OfertaPeticion(val importe: Double)

// Datos de un objeto al añadirlo a mi biblioteca o editarlo
@Serializable
data class ElementoBibliotecaPeticion(
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val conservacion: EstadoConservacion,
    val incluyeCaja: Boolean,
    val incluyeManual: Boolean,
    val comentario: String?,
    val juegoId: Long? = null,
    val region: RegionJuego? = null,
    val incluyeInsertos: Boolean = false,
)

@Serializable
data class ValoracionPeticion(val puntuacion: Int, val comentario: String?)

@Serializable
data class NuevaConversacionPeticion(val usuarioId: Long)

@Serializable
data class NuevoMensajePeticion(val texto: String)

@Serializable
data class DestacadoPeticion(val destacado: Boolean)

// Reseña de un juego al escribirla o cambiarla
@Serializable
data class ResenaPeticion(
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val puntuacion: Int,
    val texto: String?,
    // Juego del catálogo elegido en el buscador, o null si el título se escribió a mano
    val juegoId: Long? = null,
)

// Deseo nuevo, con sus condiciones opcionales (null es "me da igual")
@Serializable
data class DeseoPeticion(
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val juegoId: Long? = null,
    val region: RegionJuego? = null,
    val completitudMinima: Completitud? = null,
    val precioMaximo: Double? = null,
)

@Serializable
data class MeGustaDto(val meGustas: Long, val meGustaAMi: Boolean)

@Serializable
data class ComentarioPeticion(val texto: String)

// Reporte nuevo: según el tipo, lleva el anuncio o el usuario. Las fotos van aparte, en la misma petición
@Serializable
data class ReportePeticion(
    val tipo: TipoReporte,
    val anuncioId: Long? = null,
    val usuarioId: Long? = null,
    val categoria: CategoriaReporte,
    val asunto: String,
    val descripcion: String? = null,
)

// Petición de desbloqueo: sin sesión, así que la cuenta se demuestra con el email y la contraseña
@Serializable
data class DesbloqueoPeticion(val email: String, val contrasena: String, val mensaje: String)
