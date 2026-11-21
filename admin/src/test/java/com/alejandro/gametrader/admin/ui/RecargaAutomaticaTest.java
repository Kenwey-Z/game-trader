package com.alejandro.gametrader.admin.ui;

import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import static org.junit.jupiter.api.Assertions.assertFalse;

/** La recarga automática no toca un panel que no se ve ni una tabla con una fila elegida. */
class RecargaAutomaticaTest {

    @Test
    void unPanelQueNoSeVeNoSeRecarga() {
        assertFalse(RecargaAutomatica.sePuedeRecargar(new JPanel(), new JTable()));
    }

    @Test
    void conUnaFilaElegidaNoSeRecarga() {
        JTable tabla = new JTable(new DefaultTableModel(new Object[][] {{1L}, {2L}}, new Object[] {"id"}));
        tabla.setRowSelectionInterval(1, 1);
        assertFalse(RecargaAutomatica.sePuedeRecargar(new JPanel(), tabla));
    }
}
