package com.alejandro.gametrader.admin.datos;

import com.alejandro.gametrader.admin.modelo.TipoSancion;
import com.alejandro.gametrader.admin.modelo.Usuario;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a la tabla usuario: el login del administrador, la lista de usuarios y sus sanciones (no entrar o no
 * publicar, para siempre o hasta una fecha).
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
                SELECT id, nombre, nombre_usuario, email, ciudad, rol, bloqueado, bloqueado_hasta, motivo_bloqueo, sin_publicar, sin_publicar_hasta, motivo_sin_publicar, fecha_registro,
                       contrasena_hash, 0 AS anuncios
                FROM usuario WHERE email = ?
                """;
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Usuario usuario = leer(rs);
                boolean puede = puedeEntrar(rs.getString("contrasena_hash"), usuario.rol(), usuario.estaBloqueado(LocalDateTime.now()), contrasena);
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
                SELECT id, nombre, nombre_usuario, email, ciudad, rol, bloqueado, bloqueado_hasta, motivo_bloqueo, sin_publicar, sin_publicar_hasta, motivo_sin_publicar, fecha_registro,
                       tokens_validos_desde, 0 AS anuncios
                FROM usuario WHERE id = ?
                """;
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Usuario usuario = leer(rs);
                Timestamp desde = rs.getTimestamp("tokens_validos_desde");
                boolean vale = sesionValida(usuario.rol(), usuario.estaBloqueado(LocalDateTime.now()), creada, desde == null ? null : desde.toInstant());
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
                SELECT u.id, u.nombre, u.nombre_usuario, u.email, u.ciudad, u.rol, u.bloqueado, u.bloqueado_hasta, u.motivo_bloqueo,
                       u.sin_publicar, u.sin_publicar_hasta, u.motivo_sin_publicar, u.fecha_registro,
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
                SELECT u.id, u.nombre, u.nombre_usuario, u.email, u.ciudad, u.rol, u.bloqueado, u.bloqueado_hasta, u.motivo_bloqueo,
                       u.sin_publicar, u.sin_publicar_hasta, u.motivo_sin_publicar, u.fecha_registro,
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
     * Sanciona a un usuario: no puede entrar (SIN_ENTRAR) o no puede publicar (SIN_PUBLICAR), hasta la fecha indicada
     * o, si es null, hasta que se le quite. El motivo lo ve el usuario. A un administrador no se le puede sancionar.
     * Al bloquearlo se invalidan sus tokens, para que la sesión se corte al momento; al dejarlo sin publicar le llega un
     * aviso. Todo, con su apunte en el registro, en la misma transacción.
     */
    public void sancionar(long id, TipoSancion tipo, LocalDateTime hasta, String motivo, long adminId) throws SQLException {
        String sql = tipo == TipoSancion.SIN_ENTRAR
                ? "UPDATE usuario SET bloqueado = TRUE, bloqueado_hasta = ?, motivo_bloqueo = ?, tokens_validos_desde = NOW() WHERE id = ? AND rol <> 'ADMIN'"
                : "UPDATE usuario SET sin_publicar = TRUE, sin_publicar_hasta = ?, motivo_sin_publicar = ? WHERE id = ? AND rol <> 'ADMIN'";
        String motivoLimpio = RegistroDAO.limpiarMotivo(motivo);
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setTimestamp(1, hasta == null ? null : Timestamp.valueOf(hasta));
                    ps.setString(2, motivoLimpio);
                    ps.setLong(3, id);
                    if (ps.executeUpdate() == 0) throw new SQLException("El usuario " + id + " no existe o es administrador");
                }
                // En el aviso, el "título" es hasta cuándo (vacío: sin fecha) y el detalle, el motivo
                if (tipo == TipoSancion.SIN_PUBLICAR) {
                    AvisoDAO.crear(c, id, "SIN_PUBLICAR", hasta == null ? "" : hasta.toString(), motivoLimpio, null);
                }
                RegistroDAO.apuntarUsuario(c, adminId, tipo.accionPoner(), id, motivoLimpio, hasta);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /**
     * Quita una sanción al momento, aunque su fecha no haya llegado. Al quitar el bloqueo, su petición de desbloqueo
     * pendiente (si la hay) queda aceptada. Queda en el registro, en la misma transacción.
     */
    public void quitarSancion(long id, TipoSancion tipo, long adminId) throws SQLException {
        String sql = tipo == TipoSancion.SIN_ENTRAR
                ? "UPDATE usuario SET bloqueado = FALSE, bloqueado_hasta = NULL, motivo_bloqueo = NULL WHERE id = ?"
                : "UPDATE usuario SET sin_publicar = FALSE, sin_publicar_hasta = NULL, motivo_sin_publicar = NULL WHERE id = ?";
        String aceptarPeticion = "UPDATE peticion_desbloqueo SET estado = 'ACEPTADA', fecha_respuesta = NOW() WHERE usuario_id = ? AND estado = 'PENDIENTE'";
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setLong(1, id);
                    if (ps.executeUpdate() == 0) throw new SQLException("El usuario " + id + " no existe");
                }
                if (tipo == TipoSancion.SIN_ENTRAR) {
                    try (PreparedStatement ps = c.prepareStatement(aceptarPeticion)) {
                        ps.setLong(1, id);
                        ps.executeUpdate();
                    }
                }
                RegistroDAO.apuntarUsuario(c, adminId, tipo.accionQuitar(), id, null, null);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** La fecha de fin de una sanción que dura tantas horas desde ahora. Null (sin fecha) si las horas son null. */
    public static LocalDateTime hastaDentroDe(Long horas, LocalDateTime ahora) {
        return horas == null ? null : ahora.plusHours(horas).withNano(0);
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
                fecha(rs, "bloqueado_hasta"),
                rs.getString("motivo_bloqueo"),
                rs.getBoolean("sin_publicar"),
                fecha(rs, "sin_publicar_hasta"),
                rs.getString("motivo_sin_publicar"),
                rs.getInt("anuncios"),
                registro == null ? null : registro.toLocalDateTime());
    }

    private static LocalDateTime fecha(ResultSet rs, String columna) throws SQLException {
        Timestamp valor = rs.getTimestamp(columna);
        return valor == null ? null : valor.toLocalDateTime();
    }
}
