package com.alejandro.gametrader.admin.datos;

import com.alejandro.gametrader.admin.modelo.Reporte;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a los reportes (los tickets): listarlos con filtros, ver sus fotos, cambiar su estado con la nota interna
 * y retirar un anuncio reportado. Al cerrar un reporte se crea el aviso para su autor, que lo ve en la app.
 */
public class ReporteDAO {

    public static final List<String> ESTADOS = List.of("ABIERTO", "EN_REVISION", "RESUELTO", "DESCARTADO");
    public static final List<String> TIPOS = List.of("ANUNCIO", "USUARIO", "APP");

    // El aviso tiene un título de 150 caracteres como mucho; el asunto llega a 100, así que cabe siempre
    private static final int MAXIMO_TITULO_AVISO = 150;

    private final ConexionBD conexion;

    public ReporteDAO(ConexionBD conexion) {
        this.conexion = conexion;
    }

    /** Reportes con ese estado y tipo (vacío: todos) cuyo asunto o autor contienen el texto, los más nuevos primero. */
    public List<Reporte> listar(String estado, String tipo, String texto) throws SQLException {
        String sql = """
                SELECT r.id, r.tipo, r.categoria, r.asunto, r.descripcion, r.estado, r.nota_interna, r.fecha,
                       r.autor_id, autor.nombre_usuario AS autor, r.anuncio_id, p.titulo AS anuncio_titulo,
                       a.vendedor_id, r.usuario_reportado_id, rep.nombre_usuario AS usuario_reportado,
                       (SELECT COUNT(*) FROM reporte_foto f WHERE f.reporte_id = r.id) AS fotos
                FROM reporte r
                JOIN usuario autor ON autor.id = r.autor_id
                LEFT JOIN anuncio a ON a.id = r.anuncio_id
                LEFT JOIN producto p ON p.id = a.producto_id
                LEFT JOIN usuario rep ON rep.id = r.usuario_reportado_id
                WHERE (? = '' OR r.estado = ?) AND (? = '' OR r.tipo = ?)
                  AND (? = '' OR r.asunto LIKE ? OR autor.nombre_usuario LIKE ?)
                ORDER BY r.fecha DESC, r.id DESC
                """;
        String e = estado == null ? "" : estado;
        String t = tipo == null ? "" : tipo;
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro + "%";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, e);
            ps.setString(2, e);
            ps.setString(3, t);
            ps.setString(4, t);
            ps.setString(5, filtro);
            ps.setString(6, patron);
            ps.setString(7, patron);
            List<Reporte> reportes = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) reportes.add(leer(rs));
            }
            return reportes;
        }
    }

    /** Los nombres de archivo de las fotos de un reporte, en la carpeta de fotos de la API. */
    public List<String> fotos(long reporteId) throws SQLException {
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT archivo FROM reporte_foto WHERE reporte_id = ? ORDER BY id")) {
            ps.setLong(1, reporteId);
            List<String> archivos = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) archivos.add(rs.getString("archivo"));
            }
            return archivos;
        }
    }

    /**
     * Guarda el estado y la nota interna. Si con esto el reporte se cierra (pasa a resuelto o descartado), en la
     * misma transacción se crea el aviso para su autor: o se guardan las dos cosas o ninguna.
     */
    public void guardar(Reporte reporte, String estadoNuevo, String nota) throws SQLException {
        String tipoAviso = tipoAviso(reporte.estado(), estadoNuevo);
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("UPDATE reporte SET estado = ?, nota_interna = ? WHERE id = ?")) {
                    ps.setString(1, estadoNuevo);
                    ps.setString(2, nota == null || nota.isBlank() ? null : nota.trim());
                    ps.setLong(3, reporte.id());
                    if (ps.executeUpdate() == 0) throw new SQLException("El reporte " + reporte.id() + " no existe");
                }
                if (tipoAviso != null) {
                    try (PreparedStatement ps = c.prepareStatement("INSERT INTO aviso (usuario_id, tipo, titulo) VALUES (?, ?, ?)")) {
                        ps.setLong(1, reporte.autorId());
                        ps.setString(2, tipoAviso);
                        ps.setString(3, recortar(reporte.asunto(), MAXIMO_TITULO_AVISO));
                        ps.executeUpdate();
                    }
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Retira un anuncio reportado: deja de verse en el catálogo, pero no se borra (queda como prueba). */
    public void retirarAnuncio(long anuncioId) throws SQLException {
        try (Connection c = conexion.abrir();
             PreparedStatement ps = c.prepareStatement("UPDATE anuncio SET estado = 'RETIRADO' WHERE id = ?")) {
            ps.setLong(1, anuncioId);
            if (ps.executeUpdate() == 0) throw new SQLException("El anuncio " + anuncioId + " ya no existe");
        }
    }

    /**
     * El aviso que hay que crear al pasar de un estado a otro: solo cuando el reporte se cierra ahora (antes no
     * estaba en ese estado). Null si no hay que avisar. Separado de la consulta para poder probarlo.
     */
    static String tipoAviso(String estadoAnterior, String estadoNuevo) {
        if (estadoNuevo == null || estadoNuevo.equals(estadoAnterior)) return null;
        return switch (estadoNuevo) {
            case "RESUELTO" -> "REPORTE_RESUELTO";
            case "DESCARTADO" -> "REPORTE_DESCARTADO";
            default -> null;
        };
    }

    private static String recortar(String texto, int maximo) {
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }

    private static Reporte leer(ResultSet rs) throws SQLException {
        Timestamp fecha = rs.getTimestamp("fecha");
        return new Reporte(
                rs.getLong("id"),
                rs.getString("tipo"),
                rs.getString("categoria"),
                rs.getString("asunto"),
                rs.getString("descripcion"),
                rs.getString("estado"),
                rs.getString("nota_interna"),
                fecha == null ? null : fecha.toLocalDateTime(),
                rs.getLong("autor_id"),
                rs.getString("autor"),
                rs.getObject("anuncio_id", Long.class),
                rs.getString("anuncio_titulo"),
                rs.getObject("vendedor_id", Long.class),
                rs.getObject("usuario_reportado_id", Long.class),
                rs.getString("usuario_reportado"),
                rs.getInt("fotos"));
    }
}
