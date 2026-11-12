package com.alejandro.gametrader.modelo

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

// Amigos y chat. Igual que en el catálogo, tienen los mismos campos que el JSON de la API.
// Los amigos y el otro usuario de una conversación usan Vendedor: id, nombre y ciudad

// Solicitud de amistad que me han enviado
@Serializable
data class SolicitudAmistad(
    val id: Long,
    val usuario: Vendedor,
    val fecha: LocalDateTime,
)

// Mi relación con otro usuario. solicitudId solo viene si hay una solicitud pendiente
@Serializable
data class Relacion(
    val relacion: RelacionAmistad,
    val solicitudId: Long? = null,
)

// Una conversación de la lista del chat
@Serializable
data class Conversacion(
    val id: Long,
    val otroUsuario: Vendedor,
    val ultimoMensaje: String? = null,
    val fechaUltimoMensaje: LocalDateTime,
    val noLeidos: Long = 0,
)

@Serializable
data class MensajeChat(
    val id: Long,
    val autorId: Long,
    val texto: String,
    val fecha: LocalDateTime,
    val leido: Boolean = false,
)
