package com.alejandro.gametrader.admin.modelo;

import java.time.LocalDateTime;

/** Una fila de la tabla de desbloqueos: la petición, quién la hace y cómo va. */
public record PeticionDesbloqueo(
        long id,
        long usuarioId,
        String nombreUsuario,
        String email,
        String mensaje,
        String estado,
        String respuesta,
        LocalDateTime fecha) {

    public static final String PENDIENTE = "PENDIENTE";

    public boolean pendiente() {
        return PENDIENTE.equals(estado);
    }
}
