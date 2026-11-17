package com.alejandro.gametrader.api.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

// Usuario de la app. El rol ADMIN lo usa la app de gestión. Puede tener dos sanciones, que pone el administrador desde
// el panel: bloqueado (no puede usar la API) y sin publicar (la usa, pero no puede publicar anuncios). Con fecha
// "hasta" son temporales y se acaban solas al pasar esa fecha
@Entity
@Table(name = "usuario")
class Usuario(
    @Column(nullable = false, length = 100)
    var nombre: String,

    // @usuario: único y sin distinguir mayúsculas (lo garantiza la base de datos). Se guarda en minúsculas
    @Column(name = "nombre_usuario", nullable = false, unique = true, length = 30)
    var nombreUsuario: String,

    @Column(nullable = false, unique = true, length = 150)
    var email: String,

    @Column(name = "contrasena_hash", nullable = false)
    var contrasenaHash: String,

    @Column(length = 100)
    var ciudad: String? = null,

    // Foto de perfil: nombre del archivo en la carpeta de fotos, o null si no tiene
    var foto: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var rol: Rol = Rol.USUARIO,

    @Column(nullable = false)
    var bloqueado: Boolean = false,

    // Hasta cuándo dura el bloqueo (null: hasta que lo quite el administrador) y por qué. El motivo lo ve el usuario
    @Column(name = "bloqueado_hasta")
    var bloqueadoHasta: LocalDateTime? = null,

    @Column(name = "motivo_bloqueo", length = 500)
    var motivoBloqueo: String? = null,

    @Column(name = "sin_publicar", nullable = false)
    var sinPublicar: Boolean = false,

    @Column(name = "sin_publicar_hasta")
    var sinPublicarHasta: LocalDateTime? = null,

    @Column(name = "motivo_sin_publicar", length = 500)
    var motivoSinPublicar: String? = null,

    // Al cerrar sesión se guarda la hora: los tokens emitidos antes ya no valen, aunque no hayan caducado
    @Column(name = "tokens_validos_desde")
    var tokensValidosDesde: LocalDateTime? = null,

    // Hasta que no escribe el código que le llega por correo, no puede entrar. Las cuentas que ya existían
    // antes de la confirmación cuentan como confirmadas
    @Column(name = "email_confirmado", nullable = false)
    var emailConfirmado: Boolean = true,

    // Email nuevo que el usuario ha pedido poner y que aún no ha confirmado con el código. Mientras tanto, la
    // cuenta sigue con el email de siempre. El código usa los mismos campos que la confirmación del registro
    @Column(name = "email_pendiente", length = 150)
    var emailPendiente: String? = null,

    // Del código de confirmación solo se guarda el hash BCrypt, igual que la contraseña
    @Column(name = "codigo_confirmacion")
    var codigoConfirmacion: String? = null,

    @Column(name = "codigo_caduca")
    var codigoCaduca: LocalDateTime? = null,

    // Fallos con el código actual: a partir de unos cuantos hay que pedir otro
    @Column(name = "intentos_codigo", nullable = false)
    var intentosCodigo: Int = 0,

    // Si es false, nadie puede hacer ofertas nuevas sobre los objetos de su biblioteca
    @Column(name = "acepta_ofertas_biblioteca", nullable = false)
    var aceptaOfertasBiblioteca: Boolean = true,

    @Column(name = "fecha_registro", nullable = false, updatable = false)
    var fechaRegistro: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
) {
    // Una sanción temporal deja de valer al pasar su fecha, sin que nada tenga que quitarla
    fun estaBloqueado(ahora: LocalDateTime = LocalDateTime.now()): Boolean =
        bloqueado && (bloqueadoHasta == null || ahora.isBefore(bloqueadoHasta))

    fun puedePublicar(ahora: LocalDateTime = LocalDateTime.now()): Boolean =
        !(sinPublicar && (sinPublicarHasta == null || ahora.isBefore(sinPublicarHasta)))
}

// Lo que se le dice a la app de una sanción, en los "errores" de la respuesta: el motivo y, si es temporal, la fecha
// y los segundos que faltan. Con los segundos la app hace la cuenta atrás aunque el reloj del móvil no esté en hora
fun datosSancion(motivo: String?, hasta: LocalDateTime?, ahora: LocalDateTime = LocalDateTime.now()): Map<String, String> = buildMap {
    motivo?.let { put("motivo", it) }
    hasta?.let {
        put("hasta", it.toString())
        put("segundos", java.time.Duration.between(ahora, it).seconds.coerceAtLeast(0).toString())
    }
}
