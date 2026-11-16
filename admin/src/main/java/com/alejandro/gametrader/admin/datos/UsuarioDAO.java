package com.alejandro.gametrader.admin.datos;

import com.alejandro.gametrader.admin.modelo.Usuario;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a la tabla usuario: el login del administrador, la lista de usuarios y bloquearlos o desbloquearlos.
 * Todas las consultas usan PreparedStatement, así que lo que se escribe en el buscador no puede alterar el SQL.
 */
public class UsuarioDAO {

    private final ConexionBD conexion;

    public UsuarioDAO(ConexionBD conexion) {
        this.conexion = conexion;
    }

    /** El administrador con ese email y contraseña. Vacío si no existe, la contraseña no vale, no es ADMIN o está bloqueado. */
    public Optional<Usuario> iniciarSesion(String email, String contrasena) throws SQLException {
        String sql = """
                SELECT id, nombre, nombre_usuario, email, ciudad, rol, bloqueado, fecha_registro, contrasena_hash, 0 AS anuncios
                FROM usuario WHERE email = ?
                """;
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Usuario usuario = leer(rs);
                boolean puede = puedeEntrar(rs.getString("contrasena_hash"), usuario.rol(), usuario.bloqueado(), contrasena);
                return puede ? Optional.of(usuario) : Optional.empty();
            }
        }
    }

    /**
     * El administrador de una sesión guardada, si todavía puede entrar: sigue siendo ADMIN, no está bloqueado y no
     * ha cambiado la contraseña (ni se le han invalidado los tokens) después de guardarla.
     */
    public Optional<Usuario> recuperarSesion(long id, Instant creada) throws SQLException {
        String sql = """
                SELECT id, nombre, nombre_usuario, email, ciudad, rol, bloqueado, fecha_registro, tokens_validos_desde, 0 AS anuncios
                FROM usuario WHERE id = ?
                """;
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Usuario usuario = leer(rs);
                Timestamp desde = rs.getTimestamp("tokens_validos_desde");
                boolean vale = sesionValida(usuario.rol(), usuario.bloqueado(), creada, desde == null ? null : desde.toInstant());
                return vale ? Optional.of(usuario) : Optional.empty();
            }
        }
    }

    /** Regla de la sesión guardada, separada de la consulta para poder probarla sin base de datos. */
    static boolean sesionValida(String rol, boolean bloqueado, Instant creada, Instant tokensValidosDesde) {
        if (!Usuario.ROL_ADMIN.equals(rol) || bloqueado) return false;
        return tokensValidosDesde == null || creada.isAfter(tokensValidosDesde);
    }

    /**
     * Regla de acceso a la app de gestión: contraseña correcta (comparada con su hash BCrypt, igual que hace la
     * API), rol ADMIN y cuenta sin bloquear. Separada de la consulta para poder probarla sin base de datos.
     */
    static boolean puedeEntrar(String hash, String rol, boolean bloqueado, String contrasena) {
        if (!Usuario.ROL_ADMIN.equals(rol) || bloqueado || contrasena == null || contrasena.isEmpty()) return false;
        try {
            return BCrypt.checkpw(contrasena, hash);
        } catch (IllegalArgumentException e) {
            // Un hash con un formato que no es BCrypt no puede coincidir con ninguna contraseña
            return false;
        }
    }

    /** Usuarios cuyo nombre, @usuario, email o ciudad contienen el texto (todos si está vacío), los más nuevos primero. */
    public List<Usuario> listar(String texto) throws SQLException {
        String sql = """
                SELECT u.id, u.nombre, u.nombre_usuario, u.email, u.ciudad, u.rol, u.bloqueado, u.fecha_registro,
                       (SELECT COUNT(*) FROM anuncio a WHERE a.vendedor_id = u.id) AS anuncios
                FROM usuario u
                WHERE ? = '' OR u.nombre LIKE ? OR u.nombre_usuario LIKE ? OR u.email LIKE ? OR u.ciudad LIKE ?
                ORDER BY u.fecha_registro DESC, u.id DESC
                """;
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro + "%";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, filtro);
            ps.setString(2, patron);
            ps.setString(3, patron);
            ps.setString(4, patron);
            ps.setString(5, patron);
            List<Usuario> usuarios = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) usuarios.add(leer(rs));
            }
            return usuarios;
        }
    }

    /** Un usuario por su id, con cuántos anuncios tiene. Vacío si no existe. */
    public Optional<Usuario> buscar(long id) throws SQLException {
        String sql = """
                SELECT u.id, u.nombre, u.nombre_usuario, u.email, u.ciudad, u.rol, u.bloqueado, u.fecha_registro,
                       (SELECT COUNT(*) FROM anuncio a WHERE a.vendedor_id = u.id) AS anuncios
                FROM usuario u WHERE u.id = ?
                """;
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(leer(rs)) : Optional.empty();
            }
        }
    }

    /**
     * Bloquea o desbloquea a un usuario. A los administradores no se les puede bloquear desde aquí. Al bloquear,
     * además, se invalidan sus tokens: la API ya lo echaría en la siguiente petición, pero así es inmediato. Queda
     * apuntado en el registro de moderación, con quién lo hizo y el motivo (opcional), en la misma transacción.
     */
    public void cambiarBloqueo(long id, boolean bloquear, long adminId, String motivo) throws SQLException {
        String sql = """
                UPDATE usuario
                SET bloqueado = ?, tokens_validos_desde = IF(?, NOW(), tokens_validos_desde)
                WHERE id = ? AND rol <> 'ADMIN'
                """;
        // Al desbloquear, su petición de desbloqueo pendiente (si la hay) queda aceptada, en la misma transacción
        String aceptarPeticion = "UPDATE peticion_desbloqueo SET estado = 'ACEPTADA', fecha_respuesta = NOW() WHERE usuario_id = ? AND estado = 'PENDIENTE'";
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setBoolean(1, bloquear);
                ps.setBoolean(2, bloquear);
                ps.setLong(3, id);
                if (ps.executeUpdate() == 0) throw new SQLException("El usuario " + id + " no existe o es administrador");
                if (!bloquear) {
                    try (PreparedStatement peticion = c.prepareStatement(aceptarPeticion)) {
                        peticion.setLong(1, id);
                        peticion.executeUpdate();
                    }
                }
                RegistroDAO.apuntarUsuario(c, adminId, bloquear ? "BLOQUEAR_USUARIO" : "DESBLOQUEAR_USUARIO", id, motivo);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    private static Usuario leer(ResultSet rs) throws SQLException {
        Timestamp registro = rs.getTimestamp("fecha_registro");
        return new Usuario(
                rs.getLong("id"),
                rs.getString("nombre"),
                rs.getString("nombre_usuario"),
                rs.getString("email"),
                rs.getString("ciudad"),
                rs.getString("rol"),
                rs.getBoolean("bloqueado"),
                rs.getInt("anuncios"),
                registro == null ? null : registro.toLocalDateTime());
    }
}
