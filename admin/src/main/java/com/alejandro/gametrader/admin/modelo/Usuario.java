package com.alejandro.gametrader.admin.modelo;

import java.time.LocalDateTime;

/**
 * Una fila de la tabla de usuarios, con cuántos anuncios ha publicado y sus sanciones: bloqueado (no puede entrar)
 * y sin publicar (entra, pero no puede publicar). Con fecha "hasta" son temporales y se acaban solas.
 */
public record Usuario(
        long id,
        String nombre,
        // El @usuario, único, con el que se le reconoce en la app
        String nombreUsuario,
        String email,
        String ciudad,
        String rol,
        boolean bloqueado,
        LocalDateTime bloqueadoHasta,
        String motivoBloqueo,
        boolean sinPublicar,
        LocalDateTime sinPublicarHasta,
        String motivoSinPublicar,
        int anuncios,
        LocalDateTime fechaRegistro) {

    public static final String ROL_ADMIN = "ADMIN";

    public boolean esAdmin() {
        return ROL_ADMIN.equals(rol);
    }

    /** Si la sanción sigue en vigor: está puesta y no tiene fecha, o su fecha aún no ha llegado (igual que la API). */
    public static boolean vigente(boolean puesta, LocalDateTime hasta, LocalDateTime ahora) {
        return puesta && (hasta == null || ahora.isBefore(hasta));
    }

    public boolean estaBloqueado(LocalDateTime ahora) {
        return vigente(bloqueado, bloqueadoHasta, ahora);
    }

    public boolean noPuedePublicar(LocalDateTime ahora) {
        return vigente(sinPublicar, sinPublicarHasta, ahora);
    }

    public boolean tieneSancion(LocalDateTime ahora) {
        return estaBloqueado(ahora) || noPuedePublicar(ahora);
    }
}
