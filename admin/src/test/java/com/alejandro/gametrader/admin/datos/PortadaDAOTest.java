package com.alejandro.gametrader.admin.datos;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Cómo se nombra el juego de una portada en el registro de moderación y la marca del rechazo automático. */
class PortadaDAOTest {

    @Test
    void elJuegoSeNombraConSuPlataformaYSuRegion() {
        PortadaDAO.PortadaPendiente portada = new PortadaDAO.PortadaPendiente(
                1, 50, "Kirby's Adventure", "NES", "PAL", 3, "marcos", LocalDateTime.of(2026, 11, 18, 22, 0));
        assertEquals("Kirby's Adventure (NES, PAL)", portada.nombreJuego());
    }

    @Test
    void elRechazoAutomaticoEsUnaMarcaQueLaAppTraduce() {
        // La app la reconoce por este valor exacto (PantallaAvisos): si cambia aquí, hay que cambiarlo allí
        assertEquals("ya_tiene_caratula", PortadaDAO.MOTIVO_YA_TIENE);
    }
}
