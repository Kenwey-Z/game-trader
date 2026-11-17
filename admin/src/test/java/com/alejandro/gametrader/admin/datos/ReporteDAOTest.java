package com.alejandro.gametrader.admin.datos;

import com.alejandro.gametrader.admin.modelo.Reporte;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Tickets: cuándo se avisa al autor y a quién bloquea la acción rápida. */
class ReporteDAOTest {

    @Test
    void seAvisaSoloAlCerrarElReporte() {
        assertEquals("REPORTE_RESUELTO", ReporteDAO.tipoAviso("EN_REVISION", "RESUELTO"));
        assertEquals("REPORTE_DESCARTADO", ReporteDAO.tipoAviso("ABIERTO", "DESCARTADO"));
        // Pasar a revisión no avisa, y guardar otra vez el mismo estado (por ejemplo, solo la nota) tampoco
        assertNull(ReporteDAO.tipoAviso("ABIERTO", "EN_REVISION"));
        assertNull(ReporteDAO.tipoAviso("RESUELTO", "RESUELTO"));
    }

    @Test
    void laAccionDeBloquearVaAlReportadoOAlVendedor() {
        Reporte deUsuario = reporte("USUARIO", null, null, 7L);
        Reporte deAnuncio = reporte("ANUNCIO", 10L, 3L, null);
        Reporte deLaApp = reporte("APP", null, null, null);

        assertEquals(7L, deUsuario.usuarioABloquear());
        assertEquals(3L, deAnuncio.usuarioABloquear());
        assertNull(deLaApp.usuarioABloquear());
        assertEquals("", deLaApp.sobre());
    }

    private static Reporte reporte(String tipo, Long anuncioId, Long vendedorId, Long reportadoId) {
        return new Reporte(1, tipo, "OTRO", "Asunto", null, "ABIERTO", null, null, null, 2, "laura",
                anuncioId, anuncioId == null ? null : "Zelda", vendedorId, reportadoId, reportadoId == null ? null : "marcos", 0);
    }
}
