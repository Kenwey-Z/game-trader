package com.alejandro.gametrader.admin.datos;

import com.alejandro.gametrader.admin.modelo.EntradaRegistro;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Registro de moderación: cada acción del panel (poner o quitar una sanción, retirar o borrar un anuncio, cerrar un ticket)
 * queda apuntada con quién la hizo y por qué. Los métodos "apuntar" reciben la conexión de la acción, para que se
 * guarden en la misma transacción: o la acción y su apunte, o ninguno.
 */
public class RegistroDAO {

    public static final List<String> ACCIONES = List.of(
            "BLOQUEAR_USUARIO", "DESBLOQUEAR_USUARIO", "LIMITAR_PUBLICAR", "PERMITIR_PUBLICAR", "RETIRAR_ANUNCIO",
            "BORRAR_ANUNCIO", "CERRAR_TICKET", "APROBAR_CARATULA", "RECHAZAR_CARATULA", "SUSTITUIR_CARATULA");
    private static final DateTimeFormatter FORMATO_HASTA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int MAXIMO_MOTIVO = 500;
    private static final int MAXIMO_DESCRIPCION = 300;

    private final ConexionBD conexion;

    public RegistroDAO(ConexionBD conexion) {
        this.conexion = conexion;
    }

    /** Las acciones con ese tipo (vacío: todas) que mencionan el texto, las más nuevas primero (como mucho 500). */
    public List<EntradaRegistro> listar(String accion, String texto) throws SQLException {
        String sql = SELECT + """
                WHERE (? = '' OR r.accion = ?)
                  AND (? = '' OR r.descripcion LIKE ? OR r.motivo LIKE ? OR a.nombre_usuario LIKE ?)
                ORDER BY r.fecha DESC, r.id DESC
                LIMIT 500
                """;
        String a = accion == null ? "" : accion;
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro + "%";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, a);
            ps.setString(2, a);
            ps.setString(3, filtro);
            ps.setString(4, patron);
            ps.setString(5, patron);
            ps.setString(6, patron);
            return leer(ps);
        }
    }

    /** El historial de un usuario: lo que se le ha hecho a él y a sus anuncios. */
    public List<EntradaRegistro> deUsuario(long usuarioId) throws SQLException {
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement(SELECT + " WHERE r.usuario_id = ? ORDER BY r.fecha DESC, r.id DESC")) {
            ps.setLong(1, usuarioId);
            return leer(ps);
        }
    }

    /**
     * Apunta una acción sobre un usuario (poner o quitar una sanción). La descripción es su @usuario de ahora y, si la
     * sanción tiene fecha, hasta cuándo dura: "@marcos → 20/11/2026 18:00".
     */
    static void apuntarUsuario(Connection c, long adminId, String accion, long usuarioId, String motivo,
                               LocalDateTime hasta) throws SQLException {
        String descripcion;
        try (PreparedStatement ps = c.prepareStatement("SELECT nombre_usuario FROM usuario WHERE id = ?")) {
            ps.setLong(1, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                descripcion = rs.next() ? "@" + rs.getString(1) : "#" + usuarioId;
            }
        }
        insertar(c, adminId, accion, usuarioId, null, descripcionUsuario(descripcion, hasta), motivo);
    }

    /** "@marcos" o, con fecha de fin, "@marcos → 20/11/2026 18:00". */
    static String descripcionUsuario(String usuario, LocalDateTime hasta) {
        return hasta == null ? usuario : usuario + " → " + FORMATO_HASTA.format(hasta);
    }

    /** El título y el vendedor de un anuncio, leídos al apuntar una acción sobre él, para avisar al vendedor. */
    record DatosAnuncio(String titulo, long vendedorId) {
    }

    /**
     * Apunta una acción sobre un anuncio (retirar o borrar). Hay que llamarlo antes de borrarlo, para poder leer su
     * título y su vendedor, que quedan en el registro aunque el anuncio desaparezca.
     */
    static DatosAnuncio apuntarAnuncio(Connection c, long adminId, String accion, long anuncioId, String motivo) throws SQLException {
        String sql = "SELECT p.titulo, a.vendedor_id FROM anuncio a JOIN producto p ON p.id = a.producto_id WHERE a.id = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, anuncioId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("El anuncio " + anuncioId + " ya no existe");
                DatosAnuncio datos = new DatosAnuncio(rs.getString("titulo"), rs.getLong("vendedor_id"));
                insertar(c, adminId, accion, datos.vendedorId(), anuncioId, descripcionAnuncio(datos.titulo(), anuncioId), motivo);
                return datos;
            }
        }
    }

    /** Apunta que se ha cerrado un ticket. El motivo es la nota interna que se ha guardado con él. */
    static void apuntarTicket(Connection c, long adminId, long reporteId, String asunto, String nota) throws SQLException {
        insertar(c, adminId, "CERRAR_TICKET", null, null, "#" + reporteId + " · " + asunto, nota);
    }

    /** Apunta una decisión sobre una portada propuesta: aprobarla, rechazarla o sustituirla por otra del administrador. */
    static void apuntarCaratula(Connection c, long adminId, String accion, long usuarioId, String juego, String motivo) throws SQLException {
        insertar(c, adminId, accion, usuarioId, null, juego, motivo);
    }

    /** Cómo se nombra un anuncio en el registro: su título y su número, para poder buscarlo aunque se borre. */
    static String descripcionAnuncio(String titulo, long anuncioId) {
        return titulo + " (#" + anuncioId + ")";
    }

    /** Un motivo vacío no se guarda, y uno muy largo se recorta al tamaño de la columna. */
    static String limpiarMotivo(String motivo) {
        if (motivo == null || motivo.isBlank()) return null;
        String limpio = motivo.trim();
        return limpio.length() <= MAXIMO_MOTIVO ? limpio : limpio.substring(0, MAXIMO_MOTIVO);
    }

    private static void insertar(Connection c, long adminId, String accion, Long usuarioId, Long anuncioId,
                                 String descripcion, String motivo) throws SQLException {
        String sql = "INSERT INTO registro_moderacion (admin_id, accion, usuario_id, anuncio_id, descripcion, motivo) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, adminId);
            ps.setString(2, accion);
            if (usuarioId == null) ps.setNull(3, Types.BIGINT); else ps.setLong(3, usuarioId);
            if (anuncioId == null) ps.setNull(4, Types.BIGINT); else ps.setLong(4, anuncioId);
            ps.setString(5, descripcion.length() <= MAXIMO_DESCRIPCION ? descripcion : descripcion.substring(0, MAXIMO_DESCRIPCION));
            ps.setString(6, limpiarMotivo(motivo));
            ps.executeUpdate();
        }
    }

    private static final String SELECT = """
            SELECT r.id, r.fecha, a.nombre_usuario AS admin, r.accion, r.usuario_id, r.anuncio_id, r.descripcion, r.motivo
            FROM registro_moderacion r
            LEFT JOIN usuario a ON a.id = r.admin_id
            """;

    private static List<EntradaRegistro> leer(PreparedStatement ps) throws SQLException {
        List<EntradaRegistro> entradas = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp fecha = rs.getTimestamp("fecha");
                entradas.add(new EntradaRegistro(
                        rs.getLong("id"),
                        fecha == null ? null : fecha.toLocalDateTime(),
                        rs.getString("admin"),
                        rs.getString("accion"),
                        rs.getObject("usuario_id", Long.class),
                        rs.getObject("anuncio_id", Long.class),
                        rs.getString("descripcion"),
                        rs.getString("motivo")));
            }
        }
        return entradas;
    }
}
