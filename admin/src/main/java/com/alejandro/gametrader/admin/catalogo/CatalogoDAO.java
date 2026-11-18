package com.alejandro.gametrader.admin.catalogo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Guarda el catálogo de juegos y sus carátulas con JDBC. Guardar dos veces el mismo juego no lo repite: la clave
 * única (plataforma, título, región) hace que se actualice el que ya estaba. Por eso el importador se puede repetir.
 */
public class CatalogoDAO {

    /** Abre una conexión con la base de datos (la de siempre o una de prueba). */
    @FunctionalInterface
    public interface Conexiones {
        Connection abrir() throws SQLException;
    }

    private static final int TAMANO_LOTE = 500;

    private final Conexiones conexiones;

    public CatalogoDAO(Conexiones conexiones) {
        this.conexiones = conexiones;
    }

    /** Id de la plataforma con ese nombre en la tabla plataforma, o null si no existe. */
    public Long idPlataforma(String nombre) throws SQLException {
        try (Connection conexion = conexiones.abrir();
             PreparedStatement consulta = conexion.prepareStatement("SELECT id FROM plataforma WHERE nombre = ?")) {
            consulta.setString(1, nombre);
            try (ResultSet fila = consulta.executeQuery()) {
                return fila.next() ? fila.getLong(1) : null;
            }
        }
    }

    /**
     * Guarda los juegos de una plataforma (nuevos o actualizados) en lotes, todo en una transacción, y devuelve el id
     * de cada uno por su clave "título|región".
     */
    public Map<String, Long> guardarJuegos(long plataformaId, List<FiltroCatalogo.JuegoImportado> juegos) throws SQLException {
        String sql = "INSERT INTO juego_catalogo (plataforma_id, titulo, region, codigo_serie, nombre_original) "
                + "VALUES (?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE codigo_serie = VALUES(codigo_serie), nombre_original = VALUES(nombre_original)";
        try (Connection conexion = conexiones.abrir()) {
            conexion.setAutoCommit(false);
            try (PreparedStatement insercion = conexion.prepareStatement(sql)) {
                int enLote = 0;
                for (FiltroCatalogo.JuegoImportado juego : juegos) {
                    insercion.setLong(1, plataformaId);
                    insercion.setString(2, juego.titulo());
                    insercion.setString(3, juego.region().name());
                    insercion.setString(4, juego.codigoSerie());
                    insercion.setString(5, juego.nombreOriginal());
                    insercion.addBatch();
                    if (++enLote == TAMANO_LOTE) {
                        insercion.executeBatch();
                        enLote = 0;
                    }
                }
                insercion.executeBatch();
                conexion.commit();
            } catch (SQLException e) {
                conexion.rollback();
                throw e;
            }
            return ids(conexion, plataformaId);
        }
    }

    private Map<String, Long> ids(Connection conexion, long plataformaId) throws SQLException {
        Map<String, Long> ids = new HashMap<>();
        try (PreparedStatement consulta = conexion.prepareStatement(
                "SELECT id, titulo, region FROM juego_catalogo WHERE plataforma_id = ?")) {
            consulta.setLong(1, plataformaId);
            try (ResultSet fila = consulta.executeQuery()) {
                // La comparación de MySQL no distingue mayúsculas: se guarda la clave en minúsculas para encontrarla igual
                while (fila.next()) ids.put(clave(fila.getString(2), fila.getString(3)), fila.getLong(1));
            }
        }
        return ids;
    }

    /**
     * Borra los juegos de una plataforma que ya no están en la lista filtrada (por ejemplo, porque una regla nueva los
     * deja fuera). Sus carátulas y portadas propuestas se borran con ellos (CASCADE), y los anuncios, objetos de
     * biblioteca, deseos y reseñas que los enlazaban se quedan sin enlace (SET NULL), sin perder nada más.
     * Devuelve cuántos se han borrado.
     */
    public int borrarSobrantes(Map<String, Long> idsActuales, Collection<String> clavesValidas) throws SQLException {
        List<Long> sobrantes = idsActuales.entrySet().stream()
                .filter(e -> !clavesValidas.contains(e.getKey()))
                .map(Map.Entry::getValue)
                .toList();
        if (sobrantes.isEmpty()) return 0;
        try (Connection conexion = conexiones.abrir();
             PreparedStatement borrado = conexion.prepareStatement("DELETE FROM juego_catalogo WHERE id = ?")) {
            conexion.setAutoCommit(false);
            for (Long id : sobrantes) {
                borrado.setLong(1, id);
                borrado.addBatch();
            }
            borrado.executeBatch();
            conexion.commit();
        }
        return sobrantes.size();
    }

    /** Clave con la que se buscan los ids de guardarJuegos. */
    public static String clave(String titulo, String region) {
        return titulo.toLowerCase() + "|" + region;
    }

    /** Ids de los juegos de una plataforma que ya tienen carátula, para no volver a descargarla. */
    public Set<Long> conCaratula(long plataformaId) throws SQLException {
        Set<Long> ids = new HashSet<>();
        try (Connection conexion = conexiones.abrir();
             PreparedStatement consulta = conexion.prepareStatement(
                     "SELECT id FROM juego_catalogo WHERE plataforma_id = ? AND tiene_caratula")) {
            consulta.setLong(1, plataformaId);
            try (ResultSet fila = consulta.executeQuery()) {
                while (fila.next()) ids.add(fila.getLong(1));
            }
        }
        return ids;
    }

    /** Guarda la carátula (JPG) de un juego y lo marca como que la tiene, en la misma transacción. */
    public void guardarCaratula(long juegoId, byte[] jpg) throws SQLException {
        try (Connection conexion = conexiones.abrir()) {
            conexion.setAutoCommit(false);
            try (PreparedStatement imagen = conexion.prepareStatement(
                         "INSERT INTO caratula_juego (juego_id, imagen) VALUES (?, ?) ON DUPLICATE KEY UPDATE imagen = VALUES(imagen)");
                 PreparedStatement marca = conexion.prepareStatement(
                         "UPDATE juego_catalogo SET tiene_caratula = TRUE WHERE id = ?")) {
                imagen.setLong(1, juegoId);
                imagen.setBytes(2, jpg);
                imagen.executeUpdate();
                marca.setLong(1, juegoId);
                marca.executeUpdate();
                conexion.commit();
            } catch (SQLException e) {
                conexion.rollback();
                throw e;
            }
        }
    }
}
