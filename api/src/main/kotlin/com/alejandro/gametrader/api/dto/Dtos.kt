package com.alejandro.gametrader.api.dto

import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.model.OrigenOferta
import com.alejandro.gametrader.api.model.Rol
import com.alejandro.gametrader.api.model.TipoProducto
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.LocalDateTime

// Los DTO son lo que entra y sale por la API. Nunca se devuelven las entidades directamente
// (por ejemplo, para no enviar nunca el hash de la contraseña).
// Los campos de entrada son nullables para que, si falta alguno, la validación devuelva
// un mensaje claro por campo en vez de un error genérico.

data class ErrorResponse(
    val estado: Int,
    val mensaje: String,
    val errores: Map<String, String> = emptyMap(),
)

data class VersionResponse(
    val nombre: String,
    val version: String,
)

// ---------- Autenticación y usuarios ----------

data class RegistroRequest(
    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    val nombre: String?,

    @field:NotBlank(message = "El email es obligatorio")
    @field:Email(message = "El email no es válido")
    @field:Size(max = 150, message = "El email no puede superar los 150 caracteres")
    val email: String?,

    @field:NotBlank(message = "La contraseña es obligatoria")
    @field:Size(min = 6, max = 72, message = "La contraseña debe tener entre 6 y 72 caracteres")
    val contrasena: String?,

    @field:Size(max = 100, message = "La ciudad no puede superar los 100 caracteres")
    val ciudad: String? = null,
)

data class LoginRequest(
    @field:NotBlank(message = "El email es obligatorio")
    val email: String?,

    @field:NotBlank(message = "La contraseña es obligatoria")
    val contrasena: String?,
)

data class PerfilRequest(
    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    val nombre: String?,

    @field:Size(max = 100, message = "La ciudad no puede superar los 100 caracteres")
    val ciudad: String? = null,

    // Interruptor de Ajustes: si es null, no se cambia
    val aceptaOfertasBiblioteca: Boolean? = null,

    // Si es null no se cambia; una cadena vacía la borra
    @field:Size(max = 300, message = "La biografía no puede superar los 300 caracteres")
    val biografia: String? = null,
)

data class UsuarioResponse(
    val id: Long,
    val nombre: String,
    val email: String,
    val ciudad: String?,
    val rol: Rol,
    val fechaRegistro: LocalDateTime,
    val aceptaOfertasBiblioteca: Boolean,
    val biografia: String?,
    val fotoUrl: String?,
)

data class AuthResponse(
    val token: String,
    val usuario: UsuarioResponse,
)

// ---------- Catálogo ----------

data class PlataformaResponse(
    val id: Long,
    val nombre: String,
    val fabricante: String,
    val anioLanzamiento: Int?,
)

data class ProductoResponse(
    val id: Long,
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val plataforma: String,
)

// ---------- Anuncios ----------

data class AnuncioRequest(
    @field:NotBlank(message = "El título es obligatorio")
    @field:Size(max = 150, message = "El título no puede superar los 150 caracteres")
    val titulo: String?,

    @field:NotNull(message = "El tipo es obligatorio")
    val tipo: TipoProducto?,

    @field:NotNull(message = "La plataforma es obligatoria")
    val plataformaId: Long?,

    @field:Size(max = 2000, message = "La descripción no puede superar los 2000 caracteres")
    val descripcion: String? = null,

    @field:NotNull(message = "El precio es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El precio debe ser mayor que 0")
    @field:Digits(integer = 6, fraction = 2, message = "El precio no es válido")
    val precio: BigDecimal?,

    @field:NotNull(message = "El estado de conservación es obligatorio")
    val conservacion: EstadoConservacion?,

    val incluyeCaja: Boolean = false,
    val incluyeManual: Boolean = false,
)

data class CambioEstadoRequest(
    @field:NotNull(message = "El estado es obligatorio")
    val estado: EstadoAnuncio?,
)

data class VendedorResponse(
    val id: Long,
    val nombre: String,
    val ciudad: String?,
)

// La URL es relativa (/api/fotos/3): la app le pone delante la dirección del servidor
data class FotoResponse(
    val id: Long,
    val url: String,
    val posicion: Int,
)

data class AnuncioResponse(
    val id: Long,
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val plataforma: String,
    val descripcion: String?,
    val precio: BigDecimal,
    val conservacion: EstadoConservacion,
    val incluyeCaja: Boolean,
    val incluyeManual: Boolean,
    val estado: EstadoAnuncio,
    val fechaPublicacion: LocalDateTime,
    val fechaVenta: LocalDateTime?,
    val vendedor: VendedorResponse,
    val fotos: List<FotoResponse>,
)

// ---------- Ofertas ----------

data class OfertaRequest(
    @field:NotNull(message = "El importe es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El importe debe ser mayor que 0")
    @field:Digits(integer = 6, fraction = 2, message = "El importe no es válido")
    val importe: BigDecimal?,
)

// El email solo se envía cuando la oferta está aceptada, para que comprador y vendedor puedan contactar
data class ContactoResponse(
    val id: Long,
    val nombre: String,
    val email: String?,
)

// Oferta del Buzón. Según su origen, lleva el id del anuncio o el del objeto de la biblioteca;
// el precio y el estado solo existen si es sobre un anuncio
data class OfertaResponse(
    val id: Long,
    val origen: OrigenOferta,
    val anuncioId: Long?,
    val elementoBibliotecaId: Long?,
    val titulo: String,
    val precioAnuncio: BigDecimal?,
    val estadoAnuncio: EstadoAnuncio?,
    val importe: BigDecimal,
    val estado: EstadoOferta,
    val fecha: LocalDateTime,
    val comprador: ContactoResponse,
    val vendedor: ContactoResponse,
)

// ---------- Biblioteca personal ----------

// Datos de un objeto al añadirlo a mi biblioteca o editarlo. Igual que en los anuncios, el producto
// se reutiliza si ya existe con ese título en esa plataforma
data class ElementoBibliotecaRequest(
    @field:NotBlank(message = "El título es obligatorio")
    @field:Size(max = 150, message = "El título no puede superar los 150 caracteres")
    val titulo: String?,

    @field:NotNull(message = "El tipo es obligatorio")
    val tipo: TipoProducto?,

    @field:NotNull(message = "La plataforma es obligatoria")
    val plataformaId: Long?,

    @field:NotNull(message = "El estado de conservación es obligatorio")
    val conservacion: EstadoConservacion?,

    val incluyeCaja: Boolean = false,
    val incluyeManual: Boolean = false,

    @field:Size(max = 500, message = "El comentario no puede superar los 500 caracteres")
    val comentario: String? = null,
)

data class ElementoBibliotecaResponse(
    val id: Long,
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val plataforma: String,
    val conservacion: EstadoConservacion,
    val incluyeCaja: Boolean,
    val incluyeManual: Boolean,
    val comentario: String?,
    // Relativa, como las fotos de los anuncios. Null si el objeto no tiene foto
    val fotoUrl: String?,
    val fechaAlta: LocalDateTime,
    val propietario: VendedorResponse,
    val propietarioAceptaOfertas: Boolean,
)

// Perfil público de un usuario. Se usa también en "Descubrir bibliotecas"
data class PerfilPublicoResponse(
    val id: Long,
    val nombre: String,
    val ciudad: String?,
    val objetosBiblioteca: Long,
    // Null si nadie ha valorado todavía la biblioteca
    val valoracionMedia: Double?,
    val numeroValoraciones: Long,
    val aceptaOfertasBiblioteca: Boolean,
    val biografia: String?,
    val fotoUrl: String?,
)

data class ValoracionRequest(
    @field:NotNull(message = "La puntuación es obligatoria")
    @field:Min(value = 1, message = "La puntuación tiene que estar entre 1 y 5")
    @field:Max(value = 5, message = "La puntuación tiene que estar entre 1 y 5")
    val puntuacion: Int?,

    @field:Size(max = 500, message = "El comentario no puede superar los 500 caracteres")
    val comentario: String? = null,
)

data class ValoracionResponse(
    val id: Long,
    val autor: VendedorResponse,
    val puntuacion: Int,
    val comentario: String?,
    val fecha: LocalDateTime,
)

// ---------- Perfil: juegos favoritos y diario de reseñas ----------

// Un juego identificado como en los anuncios: si ya existe ese título en esa plataforma se reutiliza
data class JuegoRequest(
    @field:NotBlank(message = "El título es obligatorio")
    @field:Size(max = 150, message = "El título no puede superar los 150 caracteres")
    val titulo: String?,

    @field:NotNull(message = "El tipo es obligatorio")
    val tipo: TipoProducto?,

    @field:NotNull(message = "La plataforma es obligatoria")
    val plataformaId: Long?,
)

data class JuegoResponse(
    val productoId: Long,
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val plataforma: String,
)

data class ResenaRequest(
    @field:NotBlank(message = "El título es obligatorio")
    @field:Size(max = 150, message = "El título no puede superar los 150 caracteres")
    val titulo: String?,

    @field:NotNull(message = "El tipo es obligatorio")
    val tipo: TipoProducto?,

    @field:NotNull(message = "La plataforma es obligatoria")
    val plataformaId: Long?,

    // En medias estrellas: 1 = media estrella, 10 = cinco estrellas
    @field:NotNull(message = "La puntuación es obligatoria")
    @field:Min(value = 1, message = "La puntuación tiene que estar entre media y cinco estrellas")
    @field:Max(value = 10, message = "La puntuación tiene que estar entre media y cinco estrellas")
    val puntuacion: Int?,

    @field:Size(max = 2000, message = "La reseña no puede superar los 2000 caracteres")
    val texto: String? = null,
)

data class ResenaResponse(
    val id: Long,
    val juego: JuegoResponse,
    val puntuacion: Int,
    val texto: String?,
    val fecha: LocalDateTime,
    val autor: VendedorResponse,
)
