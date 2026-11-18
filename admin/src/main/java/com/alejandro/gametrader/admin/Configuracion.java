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
        Locale idioma,
        // Dirección de la API, para saber desde el panel si está encendida
        String urlApi,
        // Cómo arranca el panel el servidor: "jar" (java -jar con el .jar de la API) o "docker" (docker compose)
        String modoServidor,
        // El .jar de la API y la carpeta desde la que se arranca (donde están config/ y .env)
        String jarApi,
        String carpetaApi,
        // Carpeta con el docker-compose.yml, para el modo docker
        String carpetaDocker,
        // Dirección pública de ngrok (vacía: el panel no arranca ngrok) y el comando para lanzarlo
        String ngrokUrl,
        String ngrokComando) {

    public static final String ARCHIVO = "config.properties";

    /**
     * Lee config.properties de la carpeta desde la que se arranca la app o, si ahí no está, de la carpeta del .exe
     * (al abrirlo con un acceso directo, la carpeta de arranque puede ser otra).
     */
    public static Configuracion cargar() throws IOException {
        Properties propiedades = new Properties();
        Path archivo = buscarArchivo();
        if (archivo != null) {
            try (InputStream entrada = Files.newInputStream(archivo)) {
                propiedades.load(entrada);
            }
        }
        return desde(propiedades, System.getenv());
    }

    // jpackage le pasa al programa la ruta de su .exe en la propiedad jpackage.app-path
    private static Path buscarArchivo() {
        Path aqui = Path.of(ARCHIVO);
        if (Files.exists(aqui)) return aqui;
        String exe = System.getProperty("jpackage.app-path");
        if (exe == null) return null;
        Path junto = Path.of(exe).toAbsolutePath().getParent().resolve(ARCHIVO);
        return Files.exists(junto) ? junto : null;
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
                idioma.isBlank() ? Locale.getDefault() : Locale.forLanguageTag(idioma.trim()),
                valor(archivo, "api.url", entorno, "API_URL", "http://localhost:8080"),
                valor(archivo, "servidor.modo", entorno, "SERVIDOR_MODO", "jar"),
                valor(archivo, "servidor.jar", entorno, "SERVIDOR_JAR", "../api/build/libs/gametrader-api-1.3.1.jar"),
                valor(archivo, "servidor.carpeta", entorno, "SERVIDOR_CARPETA", "../api"),
                valor(archivo, "servidor.docker", entorno, "SERVIDOR_DOCKER", ".."),
                valor(archivo, "ngrok.url", entorno, "NGROK_URL", ""),
                valor(archivo, "ngrok.comando", entorno, "NGROK_COMANDO", "ngrok"));
    }

    /** Dirección JDBC de la base de datos, siempre en utf8mb4 para que las tildes y la ñ lleguen bien. */
    public String urlJdbc() {
        return urlJdbc("game_trader");
    }

    // La misma conexión con otra base de datos del mismo servidor (el importador del catálogo la usa para probarse
    // en una base de datos aparte)
    public String urlJdbc(String baseDatos) {
        return "jdbc:mysql://" + host + ":" + puerto + "/" + baseDatos
                + "?allowPublicKeyRetrieval=true&useSSL=false&characterEncoding=UTF-8&rewriteBatchedStatements=true";
    }

    private static String valor(Properties archivo, String clave, Map<String, String> entorno, String variable, String porDefecto) {
        String delArchivo = archivo.getProperty(clave);
        if (delArchivo != null && !delArchivo.isBlank()) return delArchivo.trim();
        String delEntorno = entorno.get(variable);
        if (delEntorno != null && !delEntorno.isBlank()) return delEntorno.trim();
        return porDefecto;
    }
}
