package com.alejandro.gametrader.datos

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.MemScope
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArrayOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryCreate
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

actual fun crearAlmacenSeguro(): AlmacenSeguro = AlmacenLlavero()

// Guarda cada valor como una "contraseña genérica" del llavero de iOS (Keychain), que el sistema cifra
// y que solo puede leer esta app
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class AlmacenLlavero : AlmacenSeguro {

    override fun leer(clave: String): String? = memScoped {
        val resultado = alloc<CFTypeRefVar>()
        val consulta = consulta(
            kSecClass to kSecClassGenericPassword,
            kSecAttrService to CFBridgingRetain(SERVICIO),
            kSecAttrAccount to CFBridgingRetain(clave),
            kSecReturnData to kCFBooleanTrue,
            kSecMatchLimit to kSecMatchLimitOne,
        )
        if (SecItemCopyMatching(consulta, resultado.ptr) != errSecSuccess) return@memScoped null
        val datos = CFBridgingRelease(resultado.value) as? NSData ?: return@memScoped null
        NSString.create(data = datos, encoding = NSUTF8StringEncoding)?.toString()
    }

    override fun guardar(clave: String, valor: String?) {
        memScoped {
            // Primero se borra lo anterior: así guardar sirve también para cambiar el valor
            SecItemDelete(
                consulta(
                    kSecClass to kSecClassGenericPassword,
                    kSecAttrService to CFBridgingRetain(SERVICIO),
                    kSecAttrAccount to CFBridgingRetain(clave),
                ),
            )
            if (valor == null) return@memScoped
            @Suppress("CAST_NEVER_SUCCEEDS")
            val datos = (valor as NSString).dataUsingEncoding(NSUTF8StringEncoding) ?: return@memScoped
            SecItemAdd(
                consulta(
                    kSecClass to kSecClassGenericPassword,
                    kSecAttrService to CFBridgingRetain(SERVICIO),
                    kSecAttrAccount to CFBridgingRetain(clave),
                    kSecValueData to CFBridgingRetain(datos),
                ),
                null,
            )
        }
    }

    // Construye el diccionario de Core Foundation que piden las funciones del llavero
    private fun MemScope.consulta(vararg parejas: Pair<CFStringRef?, CFTypeRef?>): CFDictionaryRef? {
        val claves = allocArrayOf(*parejas.map { it.first }.toTypedArray())
        val valores = allocArrayOf(*parejas.map { it.second }.toTypedArray())
        return CFDictionaryCreate(kCFAllocatorDefault, claves.reinterpret(), valores.reinterpret(), parejas.size.convert(), null, null)
    }

    private companion object {
        const val SERVICIO = "com.alejandro.gametrader"
    }
}
