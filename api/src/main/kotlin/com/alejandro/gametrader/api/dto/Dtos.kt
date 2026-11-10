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
)

data class UsuarioResponse(
    val id: Long,
    val nombre: String,
    val email: String,
    val ciudad: String?,
    val rol: Rol,
    val fechaRegistro: LocalDateTime,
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
