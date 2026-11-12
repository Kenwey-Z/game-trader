package com.alejandro.gametrader.datos

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

actual fun crearAlmacenSeguro(): AlmacenSeguro = AlmacenCifradoAndroid(ContextoAndroid.aplicacion)

// Guarda los valores en un archivo privado de la app, cifrados con AES-GCM. La clave AES se crea dentro del
// Android Keystore y nunca sale de él: la app puede usarla para cifrar y descifrar, pero no leerla
class AlmacenCifradoAndroid(contexto: Context) : AlmacenSeguro {

    private val archivo = contexto.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    override fun leer(clave: String): String? {
        val guardado = archivo.getString(clave, null) ?: return null
        // Si no se puede descifrar (por ejemplo, la clave se borró al reinstalar), se trata como si no hubiera nada
        return runCatching {
            val bytes = Base64.decode(guardado, Base64.NO_WRAP)
            val cifrador = Cipher.getInstance(TRANSFORMACION)
            cifrador.init(Cipher.DECRYPT_MODE, claveSecreta(), GCMParameterSpec(BITS_ETIQUETA, bytes, 0, BYTES_IV))
            String(cifrador.doFinal(bytes, BYTES_IV, bytes.size - BYTES_IV), Charsets.UTF_8)
        }.getOrNull()
    }

    override fun guardar(clave: String, valor: String?) {
        if (valor == null) {
            archivo.edit().remove(clave).apply()
            return
        }
        val cifrador = Cipher.getInstance(TRANSFORMACION)
        cifrador.init(Cipher.ENCRYPT_MODE, claveSecreta())
        // Se guarda el vector de inicialización (aleatorio en cada cifrado) delante del texto cifrado
        val bytes = cifrador.iv + cifrador.doFinal(valor.toByteArray(Charsets.UTF_8))
        archivo.edit().putString(clave, Base64.encodeToString(bytes, Base64.NO_WRAP)).apply()
    }

    // La clave se crea la primera vez y después se reutiliza
    private fun claveSecreta(): SecretKey {
        val almacen = KeyStore.getInstance(PROVEEDOR).apply { load(null) }
        (almacen.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVEEDOR)
        generador.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generador.generateKey()
    }

    private companion object {
        const val ARCHIVO = "almacen_seguro"
        const val PROVEEDOR = "AndroidKeyStore"
        const val ALIAS = "gametrader_datos_sensibles"
        const val TRANSFORMACION = "AES/GCM/NoPadding"
        const val BYTES_IV = 12
        const val BITS_ETIQUETA = 128
    }
}
