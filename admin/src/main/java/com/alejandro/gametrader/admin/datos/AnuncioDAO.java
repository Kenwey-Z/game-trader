package com.alejandro.gametrader.admin.datos;

import com.alejandro.gametrader.admin.modelo.Anuncio;
import com.alejandro.gametrader.admin.modelo.AnuncioDetalle;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acceso a los anuncios: listarlos con su vendedor, ver uno entero con sus fotos, y retirarlos o borrarlos si
 * incumplen las normas. Retirar y borrar quedan apuntados en el registro de moderación.
 */
public class AnuncioDAO {

    public static final List<String> ESTADOS = List.of("DISPONIBLE", "RESERVADO", "VENDIDO", "RETIRADO");

    private final ConexionBD conexion;

    public AnuncioDAO(ConexionBD conexion) {
        this.conexion = conexion;
    }

    /**
     * Anuncios cuyo título, vendedor o @usuario contienen el texto, del estado indicado (null: todos) y, si se indica,
     * solo los de ese vendedor. Los más nuevos primero.
     */
    public List<Anuncio> listar(String texto, String estado, Long vendedorId) throws SQLException {
        String sql = """
                SELECT a.id, p.titulo, pl.nombre AS plataforma, a.precio, a.estado, u.id AS vendedor_id, u.nombre AS vendedor,
                       u.nombre_usuario, a.fecha_publicacion
                FROM anuncio a
                  JOIN producto p ON p.id = a.producto_id
                  JOIN plataforma pl ON pl.id = p.plataforma_id
                  JOIN usuario u ON u.id = a.vendedor_id
                WHERE (? = '' OR p.titulo LIKE ? OR u.nombre LIKE ? OR u.nombre_usuario LIKE ?)
                  AND (? IS NULL OR a.estado = ?)
                  AND (? IS NULL OR a.vendedor_id = ?)
                ORDER BY a.fecha_publicacion DESC, a.id DESC
                """;
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro + "%";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, filtro);
            ps.setString(2, patron);
            ps.setString(3, patron);
            ps.setString(4, patron);
            ps.setString(5, estado);
            ps.setString(6, estado);
            if (vendedorId == null) {
                ps.setNull(7, Types.BIGINT);
                ps.setNull(8, Types.BIGINT);
            } else {
                ps.setLong(7, vendedorId);
                ps.setLong(8, vendedorId);
            }
            List<Anuncio> anuncios = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp publicado = rs.getTimestamp("fecha_publicacion");
                    anuncios.add(new Anuncio(
                            rs.getLong("id"),
                            rs.getString("titulo"),
                            rs.getString("plataforma"),
                            rs.getBigDecimal("precio"),
                            rs.getString("estado"),
                            rs.getLong("vendedor_id"),
                            rs.getString("vendedor"),
                            rs.getString("nombre_usuario"),
                            publicado == null ? null : publicado.toLocalDateTime()));
                }
            }
            return anuncios;
        }
    }

    /** El anuncio entero, con sus fotos en orden y su vendedor. Vacío si ya no existe. */
    public Optional<AnuncioDetalle> detalle(long id) throws SQLException {
        String sql = """
                SELECT a.id, p.titulo, p.tipo, pl.nombre AS plataforma, m.nombre AS modelo, a.precio, a.conservacion,
                       a.incluye_caja, a.incluye_manual, a.descripcion, a.estado, a.fecha_publicacion,
                       u.id AS vendedor_id, u.nombre AS vendedor, u.nombre_usuario,
                       ((u.bloqueado AND (u.bloqueado_hasta IS NULL OR u.bloqueado_hasta > NOW()))
                         OR (u.sin_publicar AND (u.sin_publicar_hasta IS NULL OR u.sin_publicar_hasta > NOW()))) AS sancionado
                FROM anuncio a
                  JOIN producto p ON p.id = a.producto_id
                  JOIN plataforma pl ON pl.id = p.plataforma_id
                  LEFT JOIN modelo m ON m.id = a.modelo_id
                  JOIN usuario u ON u.id = a.vendedor_id
                WHERE a.id = ?
                """;
        try (Connection c = conexion.abrir()) {
            List<String> fotos = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT archivo FROM foto WHERE anuncio_id = ? ORDER BY posicion")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) fotos.add(rs.getString("archivo"));
                }
            }
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return Optional.empty();
                    Timestamp publicado = rs.getTimestamp("fecha_publicacion");
                    return Optional.of(new AnuncioDetalle(
                            rs.getLong("id"),
                            rs.getString("titulo"),
                            rs.getString("tipo"),
                            rs.getString("plataforma"),
                            rs.getString("modelo"),
                            rs.getBigDecimal("precio"),
                            rs.getString("conservacion"),
                            rs.getBoolean("incluye_caja"),
                            rs.getBoolean("incluye_manual"),
                            rs.getString("descripcion"),
                            rs.getString("estado"),
                            publicado == null ? null : publicado.toLocalDateTime(),
                            rs.getLong("vendedor_id"),
                            rs.getString("vendedor"),
                            rs.getString("nombre_usuario"),
                            rs.getBoolean("sancionado"),
                            fotos));
                }
            }
        }
    }

    /**
     * Retira un anuncio: deja de verse en la app, pero no se borra (queda como prueba si se reportó). Se apunta en el
     * registro de moderación y al vendedor le llega un aviso con el motivo, en la misma transacción.
     */
    public void retirar(long id, long adminId, String motivo) throws SQLException {
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
                RegistroDAO.DatosAnuncio datos = RegistroDAO.apuntarAnuncio(c, adminId, "RETIRAR_ANUNCIO", id, motivo);
                // Al vendedor le llega un aviso con el anuncio y el motivo
                AvisoDAO.crear(c, datos.vendedorId(), "ANUNCIO_RETIRADO", datos.titulo(), RegistroDAO.limpiarMotivo(motivo), id);
                try (PreparedStatement ps = c.prepareStatement("UPDATE anuncio SET estado = 'RETIRADO' WHERE id = ?")) {
                    ps.setLong(1, id);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /**
     * Borra un anuncio. Sus fotos y sus ofertas las borra la base de datos (ON DELETE CASCADE). Si se conoce la
     * carpeta de fotos de la API, se borran también los archivos, pero solo cuando el borrado en la base de datos
     * ya se ha confirmado: así nunca queda un anuncio sin sus fotos. Se apunta en el registro antes de borrarlo,
     * para que conste su título.
     */
    public void borrar(long id, String directorioFotos, long adminId, String motivo) throws SQLException {
        List<String> archivos = new ArrayList<>();
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
                RegistroDAO.DatosAnuncio datos = RegistroDAO.apuntarAnuncio(c, adminId, "BORRAR_ANUNCIO", id, motivo);
                // El aviso no enlaza al anuncio, que va a dejar de existir: lleva su título y el motivo
                AvisoDAO.crear(c, datos.vendedorId(), "ANUNCIO_BORRADO", datos.titulo(), RegistroDAO.limpiarMotivo(motivo), null);
                try (PreparedStatement ps = c.prepareStatement("SELECT archivo FROM foto WHERE anuncio_id = ?")) {
                    ps.setLong(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) archivos.add(rs.getString("archivo"));
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM anuncio WHERE id = ?")) {
                    ps.setLong(1, id);
                    if (ps.executeUpdate() == 0) throw new SQLException("El anuncio " + id + " ya no existe");
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
        if (directorioFotos != null && !directorioFotos.isBlank()) borrarArchivos(Path.of(directorioFotos), archivos);
    }

    // Un archivo que no se puede borrar no deshace el borrado: solo queda una foto sin usar en el disco
    private static void borrarArchivos(Path carpeta, List<String> archivos) {
        Path base = carpeta.toAbsolutePath().normalize();
        for (String archivo : archivos) {
            Path ruta = base.resolve(archivo).normalize();
            // Nunca se borra nada fuera de la carpeta de fotos
            if (!ruta.startsWith(base)) continue;
            try {
                Files.deleteIfExists(ruta);
            } catch (IOException ignorado) {
                // La foto se queda en el disco, pero el anuncio ya no la usa
            }
        }
    }
}
