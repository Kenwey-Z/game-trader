package com.alejandro.gametrader.admin.modelo;

import java.time.LocalDateTime;

/** Una fila de la tabla de usuarios, con cuántos anuncios ha publicado. */
public record Usuario(
        long id,
        String nombre,
        String email,
        String ciudad,
        String rol,
        boolean bloqueado,
        int anuncios,
        LocalDateTime fechaRegistro) {

    public static final String ROL_ADMIN = "ADMIN";

    public boolean esAdmin() {
        return ROL_ADMIN.equals(rol);
    }
}
