package com.alejandro.gametrader.modelo

import kotlinx.serialization.Serializable

// Una sanción del administrador, tal como la cuenta la API: el motivo y, si es temporal, los segundos que faltan
// para que se acabe (null: sin fecha, hasta que la quite el administrador)
data class Sancion(val motivo: String? = null, val segundos: Long? = null)

// La sanción que viene en los "errores" de una respuesta 403 (cuenta bloqueada o sin poder publicar)
fun sancionDe(errores: Map<String, String>) = Sancion(errores["motivo"], errores["segundos"]?.toLongOrNull())

// Lo que interesa del perfil propio (GET /api/usuarios/me) para saber si se puede publicar
@Serializable
data class EstadoPublicar(
    val sinPublicar: Boolean = false,
    val motivoSinPublicar: String? = null,
    val sinPublicarSegundos: Long? = null,
) {
    fun sancion(): Sancion? = if (sinPublicar) Sancion(motivoSinPublicar, sinPublicarSegundos) else null
}
