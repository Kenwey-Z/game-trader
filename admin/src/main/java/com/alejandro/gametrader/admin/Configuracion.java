package com.alejandro.gametrader.admin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Datos de conexión de la app de gestión. Se leen de config.properties (que Git ignora, porque lleva la
 * contraseña de MySQL) y, si un dato no está ahí, de las mismas variables de entorno que usa la API.
 */
public record Configuracion(
        String host,
        int puerto,
        String usuario,
        String contrasena,
        String directorioFotos,
        Locale idioma) {

    public static final String ARCHIVO = "config.properties";

    /** Lee config.properties de la carpeta desde la que se arranca la app, si existe. */
    public static Configuracion cargar() throws IOException {
        Properties propiedades = new Properties();
        Path archivo = Path.of(ARCHIVO);
        if (Files.exists(archivo)) {
            try (InputStream entrada = Files.newInputStream(archivo)) {
                propiedades.load(entrada);
            }
        }
        return desde(propiedades, System.getenv());
    }

    /** Une el archivo y las variables de entorno. Separado de cargar() para poder probarlo. */
    static Configuracion desde(Properties archivo, Map<String, String> entorno) {
        String puerto = valor(archivo, "db.puerto", entorno, "DB_PORT", "3307");
        String idioma = valor(archivo, "idioma", entorno, "IDIOMA", "");
        return new Configuracion(
                valor(archivo, "db.host", entorno, "DB_HOST", "localhost"),
                Integer.parseInt(puerto.trim()),
                valor(archivo, "db.usuario", entorno, "DB_USER", "root"),
                valor(archivo, "db.contrasena", entorno, "DB_PASSWORD", ""),
                valor(archivo, "fotos.directorio", entorno, "FOTOS_DIR", ""),
                idioma.isBlank() ? Locale.getDefault() : Locale.forLanguageTag(idioma.trim()));
    }

    /** Dirección JDBC de la base de datos, siempre en utf8mb4 para que las tildes y la ñ lleguen bien. */
    public String urlJdbc() {
        return "jdbc:mysql://" + host + ":" + puerto + "/game_trader"
                + "?allowPublicKeyRetrieval=true&useSSL=false&characterEncoding=UTF-8";
    }

    private static String valor(Properties archivo, String clave, Map<String, String> entorno, String variable, String porDefecto) {
        String delArchivo = archivo.getProperty(clave);
        if (delArchivo != null && !delArchivo.isBlank()) return delArchivo.trim();
        String delEntorno = entorno.get(variable);
        if (delEntorno != null && !delEntorno.isBlank()) return delEntorno.trim();
        return porDefecto;
    }
}
