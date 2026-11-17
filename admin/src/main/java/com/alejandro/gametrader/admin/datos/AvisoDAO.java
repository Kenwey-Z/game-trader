package com.alejandro.gametrader.admin.datos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Crea los avisos que el usuario ve en la pantalla "Avisos" de la app: reporte cerrado (con la respuesta del soporte),
 * anuncio retirado o borrado (con el motivo) y sin poder publicar. La app forma el texto según el tipo, en su idioma.
 * Recibe la conexión de la acción, para que el aviso se guarde en la misma transacción.
 */
final class AvisoDAO {

    static final int MAXIMO_TITULO = 150;
    static final int MAXIMO_DETALLE = 1000;

    private AvisoDAO() {
    }

    static void crear(Connection c, long usuarioId, String tipo, String titulo, String detalle, Long anuncioId) throws SQLException {
        String sql = "INSERT INTO aviso (usuario_id, tipo, titulo, detalle, anuncio_id) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, usuarioId);
            ps.setString(2, tipo);
            ps.setString(3, recortar(titulo == null ? "" : titulo, MAXIMO_TITULO));
            String limpio = detalle == null || detalle.isBlank() ? null : recortar(detalle.trim(), MAXIMO_DETALLE);
            ps.setString(4, limpio);
            if (anuncioId == null) ps.setNull(5, Types.BIGINT); else ps.setLong(5, anuncioId);
            ps.executeUpdate();
        }
    }

    static String recortar(String texto, int maximo) {
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
