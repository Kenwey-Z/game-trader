package com.alejandro.gametrader.admin.ui;

import com.alejandro.gametrader.admin.datos.UsuarioDAO;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Duración de una sanción: la del desplegable, los días escritos o sin fecha. */
class DialogoSancionTest {

    @Test
    void laDuracionSaleEnHoras() {
        assertEquals(72L, DialogoSancion.horas(72, 5));
        assertEquals(5 * 24L, DialogoSancion.horas(DialogoSancion.OTRA, 5));
        assertNull(DialogoSancion.horas(DialogoSancion.SIN_FECHA, 5));
    }

    @Test
    void laFechaDeFinSeCuentaDesdeAhora() {
        LocalDateTime ahora = LocalDateTime.of(2026, 11, 17, 12, 0, 30, 999);
        assertEquals(LocalDateTime.of(2026, 11, 20, 12, 0, 30), UsuarioDAO.hastaDentroDe(72L, ahora));
        assertNull(UsuarioDAO.hastaDentroDe(null, ahora));
    }
}
