package com.alejandro.gametrader.modelo

import kotlinx.serialization.Serializable

// Lo que tengo pendiente, con los mismos campos que el JSON de la API. La app lo enseña como números
// en el menú y en las pestañas, y en Android el móvil avisa cuando alguno sube
@Serializable
data class Notificaciones(
    val mensajesNoLeidos: Long = 0,
    // Ofertas que me han hecho y tengo que responder
    val ofertasPorResponder: Long = 0,
    // Contraofertas que me han hecho a mí, como comprador
    val contraofertas: Long = 0,
    val solicitudesAmistad: Long = 0,
    // Avisos sin leer: reservas canceladas y anuncios nuevos de mi lista de deseos
    val avisosNoLeidos: Long = 0,
) {
    // Todo lo que está en el Buzón: mensajes, ofertas y contraofertas
    val buzon: Long get() = mensajesNoLeidos + ofertasPorResponder + contraofertas

    // Todo lo que está en el Perfil: solicitudes de amistad y avisos
    val perfil: Long get() = solicitudesAmistad + avisosNoLeidos
}
