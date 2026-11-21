package com.alejandro.gametrader.admin.ui;

import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.awt.event.HierarchyEvent;

/**
 * Recarga sola la tabla de un panel cada 30 segundos, para ver lo nuevo (anuncios, portadas, reportes...) sin pulsar
 * Buscar. Solo recarga si el administrador no está trabajando: el panel se ve, no hay otra ventana encima, no hay
 * ninguna fila elegida y no está escribiendo en un campo del panel. Así nunca se pierde lo que está haciendo (por
 * ejemplo, una respuesta a un reporte a medio escribir).
 */
public final class RecargaAutomatica {

    static final int MILISEGUNDOS = 30_000;

    private RecargaAutomatica() {
    }

    /** Empieza a recargar el panel; el temporizador se para solo cuando el panel deja de existir (al cerrar sesión). */
    public static void activar(JComponent panel, JTable tabla, Runnable recargar) {
        Timer temporizador = new Timer(MILISEGUNDOS, e -> {
            if (sePuedeRecargar(panel, tabla)) recargar.run();
        });
        panel.addHierarchyListener(e -> {
            boolean cambioDeVida = (e.getChangeFlags() & HierarchyEvent.DISPLAYABILITY_CHANGED) != 0;
            if (cambioDeVida && !panel.isDisplayable()) temporizador.stop();
        });
        temporizador.start();
    }

    static boolean sePuedeRecargar(JComponent panel, JTable tabla) {
        if (!panel.isShowing() || tabla.getSelectedRow() >= 0) return false;
        KeyboardFocusManager foco = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        Window activa = foco.getActiveWindow();
        // Con un diálogo abierto (la ficha de un anuncio, un motivo...) se espera a que se cierre
        if (activa != null && activa != SwingUtilities.getWindowAncestor(panel)) return false;
        Component conFoco = foco.getFocusOwner();
        return !(conFoco instanceof JTextComponent && SwingUtilities.isDescendingFrom(conFoco, panel));
    }
}
