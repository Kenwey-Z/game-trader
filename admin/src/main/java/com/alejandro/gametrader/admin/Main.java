package com.alejandro.gametrader.admin;

import com.alejandro.gametrader.admin.datos.ConexionBD;
import com.alejandro.gametrader.admin.datos.SesionGuardada;
import com.alejandro.gametrader.admin.datos.UsuarioDAO;
import com.alejandro.gametrader.admin.modelo.Usuario;
import com.alejandro.gametrader.admin.ui.Estilo;
import com.alejandro.gametrader.admin.ui.VentanaLogin;
import com.alejandro.gametrader.admin.ui.VentanaPrincipal;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.IOException;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;

/**
 * App de gestión de Game Trader, para el administrador: arrancar el servidor, atender reportes, bloquear usuarios,
 * borrar anuncios y sacar informes en PDF. Se conecta por JDBC a la misma base de datos que la API.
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
        Estilo.aplicar();
        ConexionBD conexion = new ConexionBD(configuracion);
        SesionGuardada sesion = new SesionGuardada();
        // Si hay una sesión de menos de 3 días y el administrador sigue pudiendo entrar, se abre el panel directamente
        Optional<Usuario> recordado = recuperarSesion(conexion, sesion);
        SwingUtilities.invokeLater(() -> {
            if (recordado.isPresent()) new VentanaPrincipal(conexion, recordado.get(), sesion).setVisible(true);
            else new VentanaLogin(conexion, sesion).setVisible(true);
        });
    }

    private static Optional<Usuario> recuperarSesion(ConexionBD conexion, SesionGuardada sesion) {
        Optional<SesionGuardada.Datos> datos = sesion.leer(Instant.now());
        if (datos.isEmpty()) return Optional.empty();
        try {
            Optional<Usuario> admin = new UsuarioDAO(conexion).recuperarSesion(datos.get().adminId(), datos.get().creada());
            if (admin.isEmpty()) sesion.borrar();
            return admin;
        } catch (SQLException e) {
            // Sin conexión con MySQL no se puede comprobar: se enseña el login, que dirá qué pasa al intentar entrar
            return Optional.empty();
        }
    }
}
