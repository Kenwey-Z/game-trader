package com.alejandro.gametrader.admin.datos;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sesión guardada del panel: dura 3 días y no se acepta nada que no tenga su formato. */
class SesionGuardadaTest {

    private static final Instant AHORA = Instant.parse("2026-11-16T22:00:00Z");

    @Test
    void valeDuranteTresDias() {
        String guardada = SesionGuardada.codificar(1, AHORA);
        var datos = SesionGuardada.decodificar(guardada, AHORA.plus(Duration.ofDays(2).plusHours(23)));
        assertTrue(datos.isPresent());
        assertEquals(1, datos.get().adminId());
        assertEquals(AHORA, datos.get().creada());
        assertFalse(SesionGuardada.decodificar(guardada, AHORA.plus(Duration.ofDays(3))).isPresent());
    }

    @Test
    void noSeAceptaUnaSesionDelFuturoNiUnTextoRaro() {
        assertFalse(SesionGuardada.decodificar(SesionGuardada.codificar(1, AHORA.plusSeconds(60)), AHORA).isPresent());
        assertFalse(SesionGuardada.decodificar("hola", AHORA).isPresent());
        assertFalse(SesionGuardada.decodificar("1;dos", AHORA).isPresent());
        assertFalse(SesionGuardada.decodificar(null, AHORA).isPresent());
    }
}
