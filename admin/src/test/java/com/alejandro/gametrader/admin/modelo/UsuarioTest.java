package com.alejandro.gametrader.admin.modelo;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Cuándo está en vigor una sanción: la misma regla que la API. */
class UsuarioTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 17, 12, 0);

    @Test
    void unaSancionConFechaSeAcabaSolaYUnaSinFechaNo() {
        assertTrue(Usuario.vigente(true, AHORA.plusMinutes(1), AHORA));
        assertFalse(Usuario.vigente(true, AHORA, AHORA));
        assertTrue(Usuario.vigente(true, null, AHORA.plusYears(5)));
        assertFalse(Usuario.vigente(false, null, AHORA));
    }
}
