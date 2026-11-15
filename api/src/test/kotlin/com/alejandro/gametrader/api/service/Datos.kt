package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.model.Anuncio
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.model.EstadoConservacion
import com.alejandro.gametrader.api.model.Plataforma
import com.alejandro.gametrader.api.model.Producto
import com.alejandro.gametrader.api.model.Rol
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import org.mockito.Mockito
import java.math.BigDecimal

// Datos de ejemplo para las pruebas de los servicios, sin base de datos

val LAURA = Usuario(nombre = "Laura", nombreUsuario = "laura", email = "laura@test.com", contrasenaHash = "x", id = 2)
val MARCOS = Usuario(nombre = "Marcos", nombreUsuario = "marcos", email = "marcos@test.com", contrasenaHash = "x", id = 3)
val ADMIN = Usuario(nombre = "Admin", nombreUsuario = "admin", email = "admin@test.com", contrasenaHash = "x", rol = Rol.ADMIN, id = 1)

val NES = Plataforma(nombre = "NES", fabricante = "Nintendo", anioLanzamiento = 1983, id = 1)

fun autenticado(usuario: Usuario) = UsuarioAutenticado(usuario.id!!, usuario.email, usuario.rol)

// Anuncio de Laura, disponible salvo que se diga otra cosa
fun anuncioDeLaura(estado: EstadoAnuncio = EstadoAnuncio.DISPONIBLE, id: Long = 10) = Anuncio(
    vendedor = LAURA,
    producto = Producto(titulo = "Super Mario Bros. 3", tipo = TipoProducto.JUEGO, plataforma = NES, id = 5),
    precio = BigDecimal("40.00"),
    conservacion = EstadoConservacion.BUENO,
    estado = estado,
    id = id,
)

// Sustituye a any() de Mockito en Kotlin, que no admite que un parámetro no nulo reciba null
@Suppress("UNCHECKED_CAST")
fun <T> cualquiera(): T {
    Mockito.any<T>()
    return null as T
}

// Igual que cualquiera(), para eq() de Mockito: devuelve el valor en vez de null
fun <T> igual(valor: T): T {
    Mockito.eq(valor)
    return valor
}

// Primeros bytes de un JPG de verdad: la API comprueba la firma del archivo, no solo el tipo declarado
val CABECERA_JPG = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3)
