package com.alejandro.gametrader.admin.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Una fila de la tabla de anuncios, con su vendedor (nombre y @usuario) para poder ir a él. */
public record Anuncio(
        long id,
        String titulo,
        String plataforma,
        BigDecimal precio,
        String estado,
        long vendedorId,
        String vendedor,
        String vendedorUsuario,
        LocalDateTime fechaPublicacion) {
}
