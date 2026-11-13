package com.alejandro.gametrader.admin.datos;

import com.alejandro.gametrader.admin.modelo.Anuncio;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** Acceso a los anuncios: listarlos con su vendedor y borrarlos (por ejemplo, si incumplen las normas). */
public class AnuncioDAO {

    public static final List<String> ESTADOS = List.of("DISPONIBLE", "RESERVADO", "VENDIDO", "RETIRADO");

    private final ConexionBD conexion;

    public AnuncioDAO(ConexionBD conexion) {
        this.conexion = conexion;
    }

    /** Anuncios cuyo título o vendedor contienen el texto, del estado indicado (null: todos), los más nuevos primero. */
    public List<Anuncio> listar(String texto, String estado) throws SQLException {
        String sql = """
                SELECT a.id, p.titulo, pl.nombre AS plataforma, a.precio, a.estado, u.nombre AS vendedor, a.fecha_publicacion
                FROM anuncio a
                  JOIN producto p ON p.id = a.producto_id
                  JOIN plataforma pl ON pl.id = p.plataforma_id
                  JOIN usuario u ON u.id = a.vendedor_id
                WHERE (? = '' OR p.titulo LIKE ? OR u.nombre LIKE ?)
                  AND (? IS NULL OR a.estado = ?)
                ORDER BY a.fecha_publicacion DESC, a.id DESC
                """;
        String filtro = texto == null ? "" : texto.trim();
        String patron = "%" + filtro + "%";
        try (Connection c = conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, filtro);
            ps.setString(2, patron);
            ps.setString(3, patron);
            ps.setString(4, estado);
            ps.setString(5, estado);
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
                            rs.getString("vendedor"),
                            publicado == null ? null : publicado.toLocalDateTime()));
                }
            }
            return anuncios;
        }
    }

    /**
     * Borra un anuncio. Sus fotos y sus ofertas las borra la base de datos (ON DELETE CASCADE). Si se conoce la
     * carpeta de fotos de la API, se borran también los archivos, pero solo cuando el borrado en la base de datos
     * ya se ha confirmado: así nunca queda un anuncio sin sus fotos.
     */
    public void borrar(long id, String directorioFotos) throws SQLException {
        List<String> archivos = new ArrayList<>();
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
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
