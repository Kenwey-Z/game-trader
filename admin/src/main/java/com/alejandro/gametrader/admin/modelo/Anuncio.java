package com.alejandro.gametrader.admin.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Una fila de la tabla de anuncios: lo que el administrador necesita para decidir si lo borra. */
public record Anuncio(
        long id,
        String titulo,
        String plataforma,
        BigDecimal precio,
        String estado,
        String vendedor,
        LocalDateTime fechaPublicacion) {
}
