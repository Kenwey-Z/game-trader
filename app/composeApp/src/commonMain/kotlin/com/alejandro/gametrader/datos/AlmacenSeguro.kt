package com.alejandro.gametrader.datos

// Guarda datos sensibles (el token de la sesión y la contraseña de la conexión) fuera de la base de
// datos normal, protegidos por el sistema: en Android, cifrados con una clave del Android Keystore que no
// se puede sacar del móvil; en iOS, en el llavero (Keychain). Así, aunque alguien copiara los archivos
// de la app, no podría leerlos
interface AlmacenSeguro {
    fun leer(clave: String): String?

    // Con valor null, borra lo que hubiera guardado con esa clave
    fun guardar(clave: String, valor: String?)
}

// Cada plataforma da su propio almacén seguro
expect fun crearAlmacenSeguro(): AlmacenSeguro
