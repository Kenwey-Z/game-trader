package com.alejandro.gametrader.api.dto

import com.alejandro.gametrader.api.model.CategoriaReporte
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.model.EstadoReporte
import com.alejandro.gametrader.api.model.OrigenOferta
import com.alejandro.gametrader.api.model.RelacionAmistad
import com.alejandro.gametrader.api.model.Rol
import com.alejandro.gametrader.api.model.TipoAviso
import com.alejandro.gametrader.api.model.TipoMensaje
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.model.TipoReporte
import com.alejandro.gametrader.api.model.RegionJuego
import com.alejandro.gametrader.api.model.Completitud
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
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

// Nombre de usuario: de 3 a 30 letras, números, punto o guion bajo. Se guarda en minúsculas
const val PATRON_NOMBRE_USUARIO = "^[A-Za-z0-9._]{3,30}$"
const val MENSAJE_NOMBRE_USUARIO = "El nombre de usuario tiene de 3 a 30 letras, números, punto o guion bajo"

data class RegistroRequest(
    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    val nombre: String?,

    @field:NotBlank(message = "El nombre de usuario es obligatorio")
    @field:Pattern(regexp = PATRON_NOMBRE_USUARIO, message = MENSAJE_NOMBRE_USUARIO)
    val nombreUsuario: String?,

    @field:NotBlank(message = "El email es obligatorio")
    @field:Email(message = "El email no es válido")
    @field:Size(max = 150, message = "El email no puede superar los 150 caracteres")
    val email: String?,

    @field:NotBlank(message = "La contraseña es obligatoria")
    @field:Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    @field:Pattern(regexp = "^(?=.*\\p{L})(?=.*\\d).*$", message = "La contraseña tiene que llevar letras y números")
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

// Cambio de contraseña desde Ajustes: la actual, para comprobar que es el dueño de la cuenta, y la nueva,
// con las mismas reglas que en el registro
data class CambioContrasenaRequest(
    @field:NotBlank(message = "Escribe tu contraseña actual")
    val contrasenaActual: String?,

    @field:NotBlank(message = "La contraseña es obligatoria")
    @field:Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    @field:Pattern(regexp = "^(?=.*\\p{L})(?=.*\\d).*$", message = "La contraseña tiene que llevar letras y números")
    val contrasenaNueva: String?,
)

data class PerfilRequest(
    @field:NotBlank(message = "El nombre es obligatorio")
    @field:Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    val nombre: String?,

    @field:Size(max = 100, message = "La ciudad no puede superar los 100 caracteres")
    val ciudad: String? = null,

    // Si es null, no se cambia
    @field:Pattern(regexp = PATRON_NOMBRE_USUARIO, message = MENSAJE_NOMBRE_USUARIO)
    val nombreUsuario: String? = null,

    // Interruptor de Ajustes: si es null, no se cambia
    val aceptaOfertasBiblioteca: Boolean? = null,
)

data class UsuarioResponse(
    val id: Long,
    val nombre: String,
    val nombreUsuario: String,
    val email: String,
    val ciudad: String?,
    val fotoUrl: String?,
    val rol: Rol,
    val fechaRegistro: LocalDateTime,
    val aceptaOfertasBiblioteca: Boolean,
    // Si ahora mismo no puede publicar: el motivo y, si es temporal, hasta cuándo y cuántos segundos faltan. Solo se
    // lo devuelve a él mismo (esta respuesta lleva su email: nunca es la de otro usuario)
    val sinPublicar: Boolean = false,
    val motivoSinPublicar: String? = null,
    val sinPublicarHasta: LocalDateTime? = null,
    val sinPublicarSegundos: Long? = null,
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
    val modelos: List<ModeloResponse>,
)

data class ModeloResponse(
    val id: Long,
    val nombre: String,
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

    // Modelo de la consola (Fat, Slim...). Opcional, y solo para consolas
    val modeloId: Long? = null,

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

    // Juego del catálogo, si se eligió en el buscador. Opcional: sin él, cuentan el título y la plataforma escritos
    val juegoId: Long? = null,

    // Ficha retro: región (si se eligió un juego del catálogo, manda la suya) e insertos
    val region: RegionJuego? = null,
    val incluyeInsertos: Boolean = false,
)

data class CambioEstadoRequest(
    @field:NotNull(message = "El estado es obligatorio")
    val estado: EstadoAnuncio?,
)

data class VendedorResponse(
    val id: Long,
    val nombre: String,
    val nombreUsuario: String,
    val ciudad: String?,
    // Null si no tiene foto de perfil
    val fotoUrl: String?,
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
    val modeloId: Long?,
    val modelo: String?,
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
    // Juego del catálogo enlazado, o null si se publicó con texto libre
    val juego: JuegoCatalogoResponse? = null,
    // Ficha retro: región, insertos y lo completo que está (Suelto, Con caja, Completo o Precintado)
    val region: RegionJuego? = null,
    val incluyeInsertos: Boolean = false,
    val completitud: Completitud = Completitud.SUELTO,
)

// ---------- Ofertas ----------

data class OfertaRequest(
    @field:NotNull(message = "El importe es obligatorio")
    @field:DecimalMin(value = "0.01", message = "El importe debe ser mayor que 0")
    @field:Digits(integer = 6, fraction = 2, message = "El importe no es válido")
    val importe: BigDecimal?,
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
    // Precio que propone el vendedor, si ha contraofertado
    val contraoferta: BigDecimal?,
    // Si se canceló la reserva, el motivo que dio quien la canceló
    val motivoCancelacion: String?,
    val estado: EstadoOferta,
    val fecha: LocalDateTime,
    val comprador: VendedorResponse,
    val vendedor: VendedorResponse,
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

    // Juego del catálogo, si se eligió en el buscador
    val juegoId: Long? = null,
    val region: RegionJuego? = null,
    val incluyeInsertos: Boolean = false,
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
    // Si es uno de sus juegos favoritos
    val destacado: Boolean,
    // Juego del catálogo enlazado: si el objeto no tiene foto, la app enseña su carátula
    val juego: JuegoCatalogoResponse? = null,
    val region: RegionJuego? = null,
    val incluyeInsertos: Boolean = false,
    val completitud: Completitud = Completitud.SUELTO,
)

// Perfil público de un usuario. Se usa también en "Descubrir bibliotecas"
data class PerfilPublicoResponse(
    val id: Long,
    val nombre: String,
    val nombreUsuario: String,
    val ciudad: String?,
    val fotoUrl: String?,
    val objetosBiblioteca: Long,
    // Null si nadie ha valorado todavía la biblioteca
    val valoracionMedia: Double?,
    val numeroValoraciones: Long,
    val aceptaOfertasBiblioteca: Boolean,
    val numeroResenas: Long,
    val numeroDeseos: Long,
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

// ---------- Amigos ----------

// Una solicitud de amistad recibida, con quién la envía
data class SolicitudAmistadResponse(
    val id: Long,
    val usuario: VendedorResponse,
    val fecha: LocalDateTime,
)

// Qué relación tengo con otro usuario. solicitudId solo viene si hay una solicitud pendiente
data class RelacionResponse(
    val relacion: RelacionAmistad,
    val solicitudId: Long?,
)

// ---------- Chat ----------

data class NuevaConversacionRequest(
    @field:NotNull(message = "El usuario es obligatorio")
    val usuarioId: Long?,
)

data class NuevoMensajeRequest(
    @field:NotBlank(message = "El mensaje no puede estar vacío")
    @field:Size(max = 1000, message = "El mensaje no puede superar los 1000 caracteres")
    val texto: String?,
)

// Una conversación en la lista: con quién es, el último mensaje y cuántos me quedan por leer
data class ConversacionResponse(
    val id: Long,
    val otroUsuario: VendedorResponse,
    val ultimoMensaje: String?,
    // Para que la app ponga "Oferta de 40 €" en vez del importe a secas. Null si no hay mensajes
    val tipoUltimoMensaje: TipoMensaje?,
    val fechaUltimoMensaje: LocalDateTime,
    val noLeidos: Long,
)

data class MensajeResponse(
    val id: Long,
    val autorId: Long,
    val tipo: TipoMensaje,
    val texto: String,
    val fecha: LocalDateTime,
    val leido: Boolean,
    // La oferta de los avisos de oferta, con su estado actual (para saber si aún se puede responder)
    val oferta: OfertaResponse?,
)

// ---------- Biblioteca: juegos favoritos ----------

data class DestacadoRequest(
    @field:NotNull(message = "Indica si es favorito")
    val destacado: Boolean?,
)

// ---------- Reseñas ----------

// Para reseñar un juego se indica igual que al anunciarlo: título, tipo y plataforma
data class ResenaRequest(
    @field:NotBlank(message = "El título es obligatorio")
    @field:Size(max = 150, message = "El título no puede superar los 150 caracteres")
    val titulo: String?,

    @field:NotNull(message = "El tipo es obligatorio")
    val tipo: TipoProducto?,

    @field:NotNull(message = "La plataforma es obligatoria")
    val plataformaId: Long?,

    // En medias estrellas: 1 es media estrella y 10 son cinco estrellas
    @field:NotNull(message = "La puntuación es obligatoria")
    @field:Min(value = 1, message = "La puntuación va de media estrella a 5 estrellas")
    @field:Max(value = 10, message = "La puntuación va de media estrella a 5 estrellas")
    val puntuacion: Int?,

    // Juego del catálogo, si se eligió en el buscador
    val juegoId: Long? = null,

    @field:Size(max = 2000, message = "La reseña no puede superar los 2000 caracteres")
    val texto: String? = null,
)

data class ResenaResponse(
    val id: Long,
    val autor: VendedorResponse,
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val plataforma: String,
    val puntuacion: Int,
    val texto: String?,
    val fecha: LocalDateTime,
    val meGustas: Long = 0,
    // Si el usuario que pide la reseña le ha dado "me gusta". Sin token, siempre false
    val meGustaAMi: Boolean = false,
    val numeroComentarios: Long = 0,
    // Juego del catálogo enlazado, para enseñar su carátula
    val juego: JuegoCatalogoResponse? = null,
)

data class MeGustaResponse(val meGustas: Long, val meGustaAMi: Boolean)

data class ComentarioRequest(
    @field:NotBlank(message = "Escribe un comentario")
    @field:Size(max = 500, message = "El comentario no puede superar los 500 caracteres")
    val texto: String?,
)

data class ComentarioResponse(
    val id: Long,
    val autor: VendedorResponse,
    val texto: String,
    val fecha: LocalDateTime,
)

// ---------- Lista de deseos ----------

data class DeseoRequest(
    @field:NotBlank(message = "El título es obligatorio")
    @field:Size(max = 150, message = "El título no puede superar los 150 caracteres")
    val titulo: String?,

    @field:NotNull(message = "El tipo es obligatorio")
    val tipo: TipoProducto?,

    @field:NotNull(message = "La plataforma es obligatoria")
    val plataformaId: Long?,

    // Juego del catálogo, si se eligió en el buscador
    val juegoId: Long? = null,

    // Condiciones opcionales: solo avisa de las copias que las cumplen
    val region: RegionJuego? = null,
    val completitudMinima: Completitud? = null,

    @field:DecimalMin(value = "0.01", message = "El precio máximo debe ser mayor que 0")
    @field:Digits(integer = 6, fraction = 2, message = "El precio máximo no es válido")
    val precioMaximo: BigDecimal? = null,
)

// anunciosDisponibles: cuántos anuncios de ese juego hay a la venta ahora mismo (de otros usuarios) que cumplen las
// condiciones del deseo
data class DeseoResponse(
    val id: Long,
    val titulo: String,
    val tipo: TipoProducto,
    val plataformaId: Long,
    val plataforma: String,
    val anunciosDisponibles: Long,
    val fecha: LocalDateTime,
    // Juego del catálogo enlazado, para enseñar su carátula
    val juego: JuegoCatalogoResponse? = null,
    val region: RegionJuego? = null,
    val completitudMinima: Completitud? = null,
    val precioMaximo: BigDecimal? = null,
)

// ---------- Actualizaciones de la app ----------

data class ActualizacionResponse(
    val versionCode: Long,
    val versionName: String,
    val notas: String?,
    // Tamaño del APK en bytes, para la barra de progreso de la descarga
    val tamano: Long,
)

// ---------- Notificaciones ----------

// Lo que tengo pendiente: la app lo enseña como números en el menú y en las pestañas, y el móvil avisa
// cuando alguno sube
data class NotificacionesResponse(
    val mensajesNoLeidos: Long,
    // Ofertas que me han hecho y tengo que responder
    val ofertasPorResponder: Long,
    // Contraofertas que me ha hecho un vendedor y tengo que responder
    val contraofertas: Long,
    val solicitudesAmistad: Long,
    // Avisos sin leer: reservas canceladas y anuncios nuevos de mi lista de deseos
    val avisosNoLeidos: Long,
)

// ---------- Confirmación del email ----------

// Respuesta del registro: todavía sin token, porque hay que confirmar el email con el código que le llega
data class RegistroResponse(val email: String)

data class ConfirmarEmailRequest(
    @field:NotBlank(message = "El email es obligatorio")
    val email: String?,

    @field:NotBlank(message = "Escribe el código")
    @field:Pattern(regexp = "^[0-9]{6}$", message = "El código tiene 6 cifras")
    val codigo: String?,
)

data class ReenviarCodigoRequest(
    @field:NotBlank(message = "El email es obligatorio")
    val email: String?,
)

// ---------- Peticiones de desbloqueo ----------

// Un usuario bloqueado pide que le desbloqueen. Como no puede iniciar sesión, demuestra que la cuenta es suya con
// su email y su contraseña
data class DesbloqueoRequest(
    @field:NotBlank(message = "El email es obligatorio")
    val email: String?,

    @field:NotBlank(message = "La contraseña es obligatoria")
    val contrasena: String?,

    @field:NotBlank(message = "Explica por qué deberíamos desbloquearte")
    @field:Size(max = 1000, message = "El mensaje no puede superar los 1000 caracteres")
    val mensaje: String?,
)

// ---------- Cambio de email ----------

// Primer paso: el email nuevo y la contraseña actual, para que no lo pueda cambiar quien coja el móvil desbloqueado
data class CambioEmailRequest(
    @field:NotBlank(message = "El email es obligatorio")
    @field:Email(message = "El email no es válido")
    @field:Size(max = 150, message = "El email no puede superar los 150 caracteres")
    val emailNuevo: String?,

    @field:NotBlank(message = "Escribe tu contraseña actual")
    val contrasenaActual: String?,
)

// Segundo paso: el código que ha llegado al email nuevo
data class ConfirmarCambioEmailRequest(
    @field:NotBlank(message = "Escribe el código")
    @field:Pattern(regexp = "^[0-9]{6}$", message = "El código tiene 6 cifras")
    val codigo: String?,
)

// Si un nombre de usuario está libre, para avisar mientras se escribe
data class DisponibleResponse(val disponible: Boolean)

// ---------- Avisos y cancelar reservas ----------

data class AvisoResponse(
    val id: Long,
    val tipo: TipoAviso,
    val titulo: String,
    val detalle: String?,
    val anuncioId: Long?,
    val leido: Boolean,
    val fecha: LocalDateTime,
)

// Cancelar una reserva (una oferta aceptada): el motivo es opcional
data class CancelarReservaRequest(
    @field:Size(max = 300, message = "El motivo no puede superar los 300 caracteres")
    val motivo: String? = null,
)

// ---------- Reportes ----------

// Reporte nuevo. Según el tipo, va el anuncio o el usuario reportado; los de la app no llevan ninguno. Las fotos
// van aparte, en la misma petición multipart
data class ReporteRequest(
    @field:NotNull(message = "Indica qué reportas")
    val tipo: TipoReporte?,

    val anuncioId: Long? = null,
    val usuarioId: Long? = null,

    @field:NotNull(message = "Elige un motivo")
    val categoria: CategoriaReporte?,

    @field:NotBlank(message = "Escribe un asunto")
    @field:Size(max = 100, message = "El asunto no puede superar los 100 caracteres")
    val asunto: String?,

    @field:Size(max = 1000, message = "La descripción no puede superar los 1000 caracteres")
    val descripcion: String? = null,
)

// Un reporte como lo ve quien lo envió: sin la nota interna del administrador
data class ReporteResponse(
    val id: Long,
    val tipo: TipoReporte,
    val categoria: CategoriaReporte,
    val asunto: String,
    val descripcion: String?,
    val estado: EstadoReporte,
    val fecha: LocalDateTime,
    val numeroFotos: Int,
    // De qué trata: el título del anuncio o el @usuario reportado (null en los de la app o si ya no existe)
    val sobre: String?,
    // Lo que le contesta el soporte al cerrarlo
    val respuesta: String? = null,
)

// ---------- Favoritos ----------

// Un anuncio de mis favoritos: el anuncio como está ahora, el precio que tenía cuando lo guardé y cuándo lo guardé
data class FavoritoResponse(
    val anuncio: AnuncioResponse,
    val precioGuardado: BigDecimal,
    val fecha: LocalDateTime,
)

// ---------- Catálogo de juegos ----------

// Un juego del catálogo. caratulaUrl es relativa, como las fotos, y null si no tiene carátula
data class JuegoCatalogoResponse(
    val id: Long,
    val titulo: String,
    val plataformaId: Long,
    val plataforma: String,
    val region: RegionJuego,
    val codigoSerie: String?,
    val caratulaUrl: String?,
)
