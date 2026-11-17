package com.alejandro.gametrader.admin.datos;

import com.alejandro.gametrader.admin.modelo.PeticionDesbloqueo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a las peticiones de desbloqueo: listarlas, aceptarlas (y desbloquear al usuario a la vez) y rechazarlas
 * con una respuesta que el usuario ve al intentar entrar en la app.
 */
public class PeticionDesbloqueoDAO {

    public static final List<String> ESTADOS = List.of("PENDIENTE", "ACEPTADA", "RECHAZADA");

    private final ConexionBD conexion;

    public PeticionDesbloqueoDAO(ConexionBD conexion) {
        this.conexion = conexion;
    }

    /** Peticiones con ese estado (vacío: todas), las pendientes primero y después las más nuevas. */
    public List<PeticionDesbloqueo> listar(String estado) throws SQLException {
        String sql = """
                SELECT p.id, p.usuario_id, u.nombre_usuario, u.email, p.mensaje, p.estado, p.respuesta, p.fecha
                FROM peticion_desbloqueo p
                JOIN usuario u ON u.id = p.usuario_id
                WHERE ? = '' OR p.estado = ?
                ORDER BY p.estado = 'PENDIENTE' DESC, p.fecha DESC, p.id DESC
                """;
        String e = estado == null ? "" : estado;
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, e);
            ps.setString(2, e);
            List<PeticionDesbloqueo> peticiones = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) peticiones.add(leer(rs));
            }
            return peticiones;
        }
    }

    /**
     * Acepta la petición y desbloquea al usuario, en la misma transacción: o las dos cosas o ninguna. El desbloqueo
     * queda en el registro de moderación.
     */
    public void aceptar(PeticionDesbloqueo peticion, long adminId) throws SQLException {
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
                responder(c, peticion.id(), "ACEPTADA", null);
                try (PreparedStatement ps = c.prepareStatement("UPDATE usuario SET bloqueado = FALSE, bloqueado_hasta = NULL, motivo_bloqueo = NULL WHERE id = ?")) {
                    ps.setLong(1, peticion.usuarioId());
                    ps.executeUpdate();
                }
                RegistroDAO.apuntarUsuario(c, adminId, "DESBLOQUEAR_USUARIO", peticion.usuarioId(), null, null);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Rechaza la petición. La respuesta (opcional) la ve el usuario al intentar entrar. */
    public void rechazar(PeticionDesbloqueo peticion, String respuesta) throws SQLException {
        try (Connection c = conexion.abrir()) {
            responder(c, peticion.id(), "RECHAZADA", respuesta == null || respuesta.isBlank() ? null : respuesta.trim());
        }
    }

    // Solo se responde una petición pendiente: si ya estaba respondida (por ejemplo, desde otro panel), se avisa
    private static void responder(Connection c, long id, String estado, String respuesta) throws SQLException {
        String sql = "UPDATE peticion_desbloqueo SET estado = ?, respuesta = ?, fecha_respuesta = NOW() WHERE id = ? AND estado = 'PENDIENTE'";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, estado);
            ps.setString(2, respuesta);
            ps.setLong(3, id);
            if (ps.executeUpdate() == 0) throw new SQLException("La petición " + id + " ya estaba respondida");
        }
    }

    private static PeticionDesbloqueo leer(ResultSet rs) throws SQLException {
        Timestamp fecha = rs.getTimestamp("fecha");
        return new PeticionDesbloqueo(
                rs.getLong("id"),
                rs.getLong("usuario_id"),
                rs.getString("nombre_usuario"),
                rs.getString("email"),
                rs.getString("mensaje"),
                rs.getString("estado"),
                rs.getString("respuesta"),
                fecha == null ? null : fecha.toLocalDateTime());
    }
}
