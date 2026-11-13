package com.alejandro.gametrader.admin.datos;

import com.alejandro.gametrader.admin.Configuracion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Abre conexiones JDBC con la base de datos game_trader. Cada operación abre la suya y la cierra al terminar
 * (try-with-resources): para una app de un solo administrador no hace falta un pool de conexiones.
 */
public class ConexionBD {

    private final Configuracion configuracion;

    public ConexionBD(Configuracion configuracion) {
        this.configuracion = configuracion;
    }

    public Connection abrir() throws SQLException {
        return DriverManager.getConnection(configuracion.urlJdbc(), configuracion.usuario(), configuracion.contrasena());
    }

    public Configuracion configuracion() {
        return configuracion;
    }
}
