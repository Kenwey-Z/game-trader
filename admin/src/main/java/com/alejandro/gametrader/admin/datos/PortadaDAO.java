package com.alejandro.gametrader.admin.datos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Portadas que suben los usuarios para los juegos del catálogo sin carátula. El administrador las revisa: las aprueba
 * (pasan a ser la carátula del juego), las rechaza con un motivo o las sustituye por una suya. Cada decisión va en una
 * transacción con su aviso al usuario y su apunte en el registro de moderación: o todo o nada.
 */
public class PortadaDAO {

    /** Una portada pendiente, con los datos del juego y de quien la manda. */
    public record PortadaPendiente(long id, long juegoId, String titulo, String plataforma, String region,
                                   long usuarioId, String nombreUsuario, LocalDateTime fecha) {
        /** Cómo se nombra el juego en el registro y en el aviso: "Kirby's Adventure (NES, PAL)". */
        public String nombreJuego() {
            return titulo + " (" + plataforma + ", " + region + ")";
        }
    }

    // Motivo con el que se rechazan solas las demás portadas pendientes de un juego cuando ya tiene una. Es una marca, no
    // un texto: la app la reconoce y la enseña en el idioma de cada usuario
    public static final String MOTIVO_YA_TIENE = "ya_tiene_caratula";

    private final ConexionBD conexion;

    public PortadaDAO(ConexionBD conexion) {
        this.conexion = conexion;
    }

    /** Las portadas pendientes, de la más antigua a la más nueva (por orden de llegada). */
    public List<PortadaPendiente> pendientes() throws SQLException {
        String sql = """
                SELECT p.id, p.juego_id, j.titulo, pl.nombre AS plataforma, j.region, p.usuario_id, u.nombre_usuario, p.fecha
                FROM caratula_propuesta p
                JOIN juego_catalogo j ON j.id = p.juego_id
                JOIN plataforma pl ON pl.id = j.plataforma_id
                JOIN usuario u ON u.id = p.usuario_id
                WHERE p.estado = 'PENDIENTE'
                ORDER BY p.fecha, p.id
                """;
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            List<PortadaPendiente> lista = new ArrayList<>();
            while (rs.next()) {
                lista.add(new PortadaPendiente(rs.getLong("id"), rs.getLong("juego_id"), rs.getString("titulo"),
                        rs.getString("plataforma"), rs.getString("region"), rs.getLong("usuario_id"),
                        rs.getString("nombre_usuario"), rs.getTimestamp("fecha").toLocalDateTime()));
            }
            return lista;
        }
    }

    /** La imagen de la portada propuesta (JPG). */
    public byte[] imagenPropuesta(long propuestaId) throws SQLException {
        return leerImagen("SELECT imagen FROM caratula_propuesta WHERE id = ?", propuestaId);
    }

    /** La carátula que tiene ahora el juego, o null si no tiene. */
    public byte[] caratulaActual(long juegoId) throws SQLException {
        return leerImagen("SELECT imagen FROM caratula_juego WHERE juego_id = ?", juegoId);
    }

    private byte[] leerImagen(String sql, long id) throws SQLException {
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBytes(1) : null;
            }
        }
    }

    /** La portada pasa a ser la carátula del juego. Al usuario le llega el aviso de que se ha aprobado. */
    public void aprobar(PortadaPendiente portada, long adminId) throws SQLException {
        enTransaccion(c -> {
            marcar(c, portada.id(), "APROBADA", null, adminId);
            ponerCaratula(c, portada.juegoId(), imagenDe(c, portada.id()));
            AvisoDAO.crear(c, portada.usuarioId(), "CARATULA_APROBADA", portada.titulo(), null, null);
            RegistroDAO.apuntarCaratula(c, adminId, "APROBAR_CARATULA", portada.usuarioId(), portada.nombreJuego(), null);
            rechazarLasDemas(c, portada, adminId);
        });
    }

    /** Rechaza la portada. El motivo (opcional) lo ve el usuario en su aviso. */
    public void rechazar(PortadaPendiente portada, String motivo, long adminId) throws SQLException {
        String limpio = motivo == null || motivo.isBlank() ? null : motivo.trim();
        enTransaccion(c -> {
            marcar(c, portada.id(), "RECHAZADA", limpio, adminId);
            AvisoDAO.crear(c, portada.usuarioId(), "CARATULA_RECHAZADA", portada.titulo(), limpio, null);
            RegistroDAO.apuntarCaratula(c, adminId, "RECHAZAR_CARATULA", portada.usuarioId(), portada.nombreJuego(), limpio);
        });
    }

    /**
     * El administrador pone otra carátula (ya reducida a JPG) en lugar de la propuesta. Para el usuario es como si se
     * hubiera aprobado: el juego ya tiene carátula gracias a su aviso.
     */
    public void sustituir(PortadaPendiente portada, byte[] jpg, long adminId) throws SQLException {
        enTransaccion(c -> {
            marcar(c, portada.id(), "SUSTITUIDA", null, adminId);
            ponerCaratula(c, portada.juegoId(), jpg);
            AvisoDAO.crear(c, portada.usuarioId(), "CARATULA_APROBADA", portada.titulo(), null, null);
            RegistroDAO.apuntarCaratula(c, adminId, "SUSTITUIR_CARATULA", portada.usuarioId(), portada.nombreJuego(), null);
            rechazarLasDemas(c, portada, adminId);
        });
    }

    // Solo se decide sobre una portada pendiente: si ya estaba revisada (por ejemplo, desde otro panel), se avisa
    private static void marcar(Connection c, long id, String estado, String motivo, long adminId) throws SQLException {
        String sql = "UPDATE caratula_propuesta SET estado = ?, motivo = ?, fecha_revision = NOW(), revisor_id = ? WHERE id = ? AND estado = 'PENDIENTE'";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, estado);
            ps.setString(2, motivo);
            ps.setLong(3, adminId);
            ps.setLong(4, id);
            if (ps.executeUpdate() == 0) throw new SQLException("La portada " + id + " ya estaba revisada");
        }
    }

    private static byte[] imagenDe(Connection c, long propuestaId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT imagen FROM caratula_propuesta WHERE id = ?")) {
            ps.setLong(1, propuestaId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("La portada " + propuestaId + " ya no existe");
                return rs.getBytes(1);
            }
        }
    }

    private static void ponerCaratula(Connection c, long juegoId, byte[] jpg) throws SQLException {
        try (PreparedStatement imagen = c.prepareStatement(
                     "INSERT INTO caratula_juego (juego_id, imagen) VALUES (?, ?) ON DUPLICATE KEY UPDATE imagen = VALUES(imagen)");
             PreparedStatement marca = c.prepareStatement("UPDATE juego_catalogo SET tiene_caratula = TRUE WHERE id = ?")) {
            imagen.setLong(1, juegoId);
            imagen.setBytes(2, jpg);
            imagen.executeUpdate();
            marca.setLong(1, juegoId);
            marca.executeUpdate();
        }
    }

    // Cuando el juego ya tiene carátula, las demás portadas pendientes de ese juego ya no hacen falta: se rechazan
    // con un motivo amable, y a cada usuario le llega su aviso
    private static void rechazarLasDemas(Connection c, PortadaPendiente aprobada, long adminId) throws SQLException {
        List<long[]> demas = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, usuario_id FROM caratula_propuesta WHERE juego_id = ? AND estado = 'PENDIENTE' AND id <> ?")) {
            ps.setLong(1, aprobada.juegoId());
            ps.setLong(2, aprobada.id());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) demas.add(new long[]{rs.getLong(1), rs.getLong(2)});
            }
        }
        for (long[] otra : demas) {
            marcar(c, otra[0], "RECHAZADA", MOTIVO_YA_TIENE, adminId);
            AvisoDAO.crear(c, otra[1], "CARATULA_RECHAZADA", aprobada.titulo(), MOTIVO_YA_TIENE, null);
        }
    }

    @FunctionalInterface
    private interface Operacion {
        void ejecutar(Connection c) throws SQLException;
    }

    private void enTransaccion(Operacion operacion) throws SQLException {
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
                operacion.ejecutar(c);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
