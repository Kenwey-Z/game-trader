package com.alejandro.gametrader.admin;

import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.ui.VentanaLogin;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.IOException;

/**
 * App de gestión de Game Trader, para el administrador: bloquear usuarios, borrar anuncios y sacar informes en
 * PDF. Se conecta por JDBC a la misma base de datos que la API.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Configuracion configuracion;
        try {
            configuracion = Configuracion.cargar();
        } catch (IOException | NumberFormatException e) {
            JOptionPane.showMessageDialog(null, Configuracion.ARCHIVO + ": " + e.getMessage(), "Game Trader", JOptionPane.ERROR_MESSAGE);
            return;
        }
        Textos.usarIdioma(configuracion.idioma());
        FlatLightLaf.setup();
        SwingUtilities.invokeLater(() -> new VentanaLogin(new ConexionBD(configuracion)).setVisible(true));
    }
}
