package com.alejandro.gametrader.admin.modelo;

import java.time.LocalDateTime;

/**
 * Una acción del registro de moderación: quién la hizo, qué hizo, sobre qué (el usuario o el anuncio afectados, si
 * siguen existiendo) y por qué.
 */
public record EntradaRegistro(
        long id,
        LocalDateTime fecha,
        String admin,
        String accion,
        Long usuarioId,
        Long anuncioId,
        String descripcion,
        String motivo) {
}
