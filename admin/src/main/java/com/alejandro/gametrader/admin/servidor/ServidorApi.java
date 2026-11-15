package com.alejandro.gametrader.admin.servidor;

import com.alejandro.gametrader.admin.Configuracion;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Arranca y para la API desde el panel, comprueba si responde y lee su log. Hay dos modos: "jar" lanza
 * java -jar con el .jar de la API (la salida va a logs/api.log y el número de proceso a logs/api.pid, para poder
 * pararla aunque el panel se haya cerrado entre medias) y "docker" usa docker compose.
 */
public class ServidorApi {

    public static final String MODO_DOCKER = "docker";
    private static final Duration ESPERA_COMPROBACION = Duration.ofSeconds(3);

    private final Configuracion configuracion;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(ESPERA_COMPROBACION).build();

    public ServidorApi(Configuracion configuracion) {
        this.configuracion = configuracion;
    }

    public boolean esDocker() {
        return MODO_DOCKER.equalsIgnoreCase(configuracion.modoServidor());
    }

    /** Si la API contesta en /api/version. Con cualquier fallo (apagada, sin red...) se considera apagada. */
    public boolean responde() {
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlVersion(configuracion.urlApi())))
                    .timeout(ESPERA_COMPROBACION)
                    .GET()
                    .build();
            return http.send(peticion, HttpResponse.BodyHandlers.discarding()).statusCode() == 200;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public void arrancar() throws IOException {
        if (esDocker()) {
            ejecutarYEsperar(comandoDocker("up", "-d"), Path.of(configuracion.carpetaDocker()));
            return;
        }
        Path jar = Path.of(configuracion.jarApi()).toAbsolutePath().normalize();
        if (!Files.isRegularFile(jar)) throw new IOException("No existe el .jar de la API: " + jar);
        Path carpeta = Path.of(configuracion.carpetaApi()).toAbsolutePath().normalize();
        Files.createDirectories(carpeta.resolve("logs"));
        Process proceso = new ProcessBuilder(comandoJar(javaActual(), jar.toString()))
                .directory(carpeta.toFile())
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.to(archivoLog().toFile()))
                .start();
        Files.writeString(archivoPid(), Long.toString(proceso.pid()));
    }

    /**
     * Para la API. En modo jar, solo la que arrancó el panel (la del archivo api.pid): si se arrancó de otra
     * forma, hay que pararla desde allí. Devuelve false si no había nada que parar.
     */
    public boolean parar() throws IOException {
        if (esDocker()) {
            ejecutarYEsperar(comandoDocker("down"), Path.of(configuracion.carpetaDocker()));
            return true;
        }
        Optional<ProcessHandle> proceso = procesoArrancado();
        Files.deleteIfExists(archivoPid());
        if (proceso.isEmpty()) return false;
        ProcessHandle api = proceso.get();
        api.destroy();
        try {
            api.onExit().get(15, TimeUnit.SECONDS);
        } catch (Exception e) {
            api.destroyForcibly();
        }
        return true;
    }

    /** Las últimas líneas del log: el archivo de la API en modo jar, o docker compose logs. */
    public List<String> ultimasLineas(int cuantas) throws IOException {
        if (esDocker()) {
            return ultimas(ejecutarYLeer(comandoDocker("logs", "--tail=" + cuantas), Path.of(configuracion.carpetaDocker())), cuantas);
        }
        Path log = archivoLog();
        if (!Files.exists(log)) return List.of();
        String texto = new String(Files.readAllBytes(log), StandardCharsets.UTF_8);
        return ultimas(Arrays.asList(texto.split("\\R")), cuantas);
    }

    // ---------- Partes separadas para poder probarlas ----------

    static String urlVersion(String urlApi) {
        String base = urlApi.trim();
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        return base + "/api/version";
    }

    static List<String> comandoJar(String java, String jar) {
        return List.of(java, "-jar", jar);
    }

    static List<String> comandoDocker(String... argumentos) {
        List<String> comando = new ArrayList<>(List.of("docker", "compose"));
        comando.addAll(List.of(argumentos));
        return comando;
    }

    static List<String> ultimas(List<String> lineas, int cuantas) {
        return lineas.subList(Math.max(0, lineas.size() - cuantas), lineas.size());
    }

    // ---------- Ayudas ----------

    private Optional<ProcessHandle> procesoArrancado() throws IOException {
        Path pid = archivoPid();
        if (!Files.exists(pid)) return Optional.empty();
        try {
            return ProcessHandle.of(Long.parseLong(Files.readString(pid).trim())).filter(ProcessHandle::isAlive);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private Path archivoLog() {
        return Path.of(configuracion.carpetaApi()).toAbsolutePath().normalize().resolve("logs").resolve("api.log");
    }

    private Path archivoPid() {
        return Path.of(configuracion.carpetaApi()).toAbsolutePath().normalize().resolve("logs").resolve("api.pid");
    }

    // El mismo Java con el que funciona el panel (JDK 21 o más nuevo, que también vale para la API)
    private static String javaActual() {
        return ProcessHandle.current().info().command().orElse("java");
    }

    private static void ejecutarYEsperar(List<String> comando, Path carpeta) throws IOException {
        ejecutarYLeer(comando, carpeta);
    }

    // Ejecuta un comando y devuelve lo que escribe. Si termina con error, lanza la excepción con su salida
    private static List<String> ejecutarYLeer(List<String> comando, Path carpeta) throws IOException {
        Process proceso = new ProcessBuilder(comando).directory(carpeta.toFile()).redirectErrorStream(true).start();
        try (InputStream entrada = proceso.getInputStream()) {
            String texto = new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
            proceso.waitFor(60, TimeUnit.SECONDS);
            if (proceso.exitValue() != 0) throw new IOException(String.join(" ", comando) + ":\n" + texto);
            return texto.isBlank() ? List.of() : Arrays.asList(texto.split("\\R"));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
    }
}
