package com.alejandro.gametrader.datos

import com.sun.jna.platform.win32.Crypt32Util
import java.io.File
import java.util.Base64
import java.util.Properties

actual fun crearAlmacenSeguro(): AlmacenSeguro = AlmacenDpapi(File(carpetaDatos, "sesion.properties"))

// Guarda cada valor cifrado con DPAPI, el cifrado de Windows ligado a la cuenta del usuario: aunque alguien copie
// el archivo, solo se puede descifrar con la misma cuenta de Windows. En el archivo va en Base64
class AlmacenDpapi(private val archivo: File) : AlmacenSeguro {

    @Synchronized
    override fun leer(clave: String): String? {
        val cifrado = cargar().getProperty(clave) ?: return null
        return try {
            String(Crypt32Util.cryptUnprotectData(Base64.getDecoder().decode(cifrado)), Charsets.UTF_8)
        } catch (e: Exception) {
            // Un valor que no se puede descifrar (de otra cuenta de Windows, o estropeado) es como si no estuviera
            null
        }
    }

    @Synchronized
    override fun guardar(clave: String, valor: String?) {
        val propiedades = cargar()
        if (valor == null) {
            propiedades.remove(clave)
        } else {
            val cifrado = Crypt32Util.cryptProtectData(valor.toByteArray(Charsets.UTF_8))
            propiedades.setProperty(clave, Base64.getEncoder().encodeToString(cifrado))
        }
        archivo.outputStream().use { propiedades.store(it, null) }
    }

    private fun cargar(): Properties = Properties().apply {
        if (archivo.exists()) archivo.inputStream().use { load(it) }
    }
}
