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
 * Arranca y para el servidor desde el panel: la API y, si está configurado, ngrok, que la publica en internet para
 * que la app funcione desde cualquier red. Comprueba si responden y lee sus logs.
 * La API tiene dos modos: "jar" lanza java -jar con el .jar de la API y "docker" usa docker compose. Lo que arranca
 * el panel guarda su salida en logs/*.log y su número de proceso en logs/*.pid, para poder pararlo aunque el panel
 * se haya cerrado entre medias.
 */
public class ServidorApi {

    public static final String MODO_DOCKER = "docker";
    private static final Duration ESPERA_COMPROBACION = Duration.ofSeconds(3);
    // Lo que contesta ngrok cuando la dirección no tiene ningún túnel abierto
    static final String NGROK_SIN_TUNEL = "ERR_NGROK_3200";

    private final Configuracion configuracion;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(ESPERA_COMPROBACION).build();

    public ServidorApi(Configuracion configuracion) {
        this.configuracion = configuracion;
    }

    public boolean esDocker() {
        return MODO_DOCKER.equalsIgnoreCase(configuracion.modoServidor());
    }

    /** Si el panel se encarga de ngrok: solo cuando hay una dirección de ngrok en la configuración. */
    public boolean usaNgrok() {
        return !configuracion.ngrokUrl().isBlank();
    }

    /** Si la API contesta en /api/version. Con cualquier fallo (apagada, sin red...) se considera apagada. */
    public boolean responde() {
        return consultar(configuracion.urlApi()).map(r -> r.statusCode() == 200).orElse(false);
    }

    /**
     * Si el túnel de ngrok está abierto. Se mira la cabecera de error de ngrok y no solo el 200: con la API parada,
     * el túnel sigue abierto (ngrok contesta con otro error) y no hay que arrancar un segundo ngrok.
     */
    public boolean tunelAbierto() {
        if (!usaNgrok()) return false;
        return consultar(configuracion.ngrokUrl())
                .map(r -> tunelAbierto(r.headers().firstValue("Ngrok-Error-Code").orElse(null)))
                .orElse(false);
    }

    /** Si la app llega a la API desde internet: el túnel está abierto y la API contesta a través de él. */
    public boolean respondeDesdeInternet() {
        return usaNgrok() && consultar(configuracion.ngrokUrl()).map(r -> r.statusCode() == 200).orElse(false);
    }

    /** Arranca lo que esté parado: la API y, si se usa, ngrok. Lo que ya funciona no se toca. */
    public void arrancar() throws IOException {
        if (!responde()) arrancarApi();
        if (usaNgrok() && !tunelAbierto()) arrancarNgrok();
    }

    /**
     * Para la API y ngrok. En modo jar, solo lo que arrancó el panel (lo de los archivos .pid): lo que se arrancó
     * de otra forma hay que pararlo desde allí. Devuelve false si no había nada que parar.
     */
    public boolean parar() throws IOException {
        boolean ngrok = pararProceso(archivo("ngrok.pid"));
        if (esDocker()) {
            ejecutarYEsperar(comandoDocker("down"), Path.of(configuracion.carpetaDocker()));
            return true;
        }
        return pararProceso(archivo("api.pid")) || ngrok;
    }

    /** Las últimas líneas del log de la API: el archivo de la API en modo jar, o docker compose logs. */
    public List<String> ultimasLineas(int cuantas) throws IOException {
        if (esDocker()) {
            return ultimas(ejecutarYLeer(comandoDocker("logs", "--tail=" + cuantas), Path.of(configuracion.carpetaDocker())), cuantas);
        }
        return ultimasDe(archivo("api.log"), cuantas);
    }

    /** Las últimas líneas del log de ngrok (solo existe si lo arrancó el panel). */
    public List<String> ultimasLineasNgrok(int cuantas) throws IOException {
        return ultimasDe(archivo("ngrok.log"), cuantas);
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

    /** ngrok http <puerto> --url <dirección>, con el log en la salida para guardarlo en logs/ngrok.log. */
    static List<String> comandoNgrok(String ngrok, int puerto, String url) {
        return List.of(ngrok, "http", Integer.toString(puerto), "--url", url.trim(), "--log", "stdout");
    }

    /** El puerto de la API local, sacado de su dirección (http://localhost:8080 → 8080). */
    static int puertoDe(String urlApi) {
        try {
            URI uri = URI.create(urlApi.trim());
            if (uri.getPort() > 0) return uri.getPort();
            return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
        } catch (IllegalArgumentException e) {
            return 8080;
        }
    }

    static boolean tunelAbierto(String codigoErrorNgrok) {
        return !NGROK_SIN_TUNEL.equals(codigoErrorNgrok);
    }

    static List<String> ultimas(List<String> lineas, int cuantas) {
        return lineas.subList(Math.max(0, lineas.size() - cuantas), lineas.size());
    }

    // ---------- Ayudas ----------

    private void arrancarApi() throws IOException {
        if (esDocker()) {
            ejecutarYEsperar(comandoDocker("up", "-d"), Path.of(configuracion.carpetaDocker()));
            return;
        }
        Path jar = Path.of(configuracion.jarApi()).toAbsolutePath().normalize();
        if (!Files.isRegularFile(jar)) throw new IOException("No existe el .jar de la API: " + jar);
        lanzar(comandoJar(javaActual(), jar.toString()), carpetaApi(), "api");
    }

    private void arrancarNgrok() throws IOException {
        List<String> comando = comandoNgrok(configuracion.ngrokComando(), puertoDe(configuracion.urlApi()), configuracion.ngrokUrl());
        try {
            lanzar(comando, carpetaApi(), "ngrok");
        } catch (IOException e) {
            throw new IOException("No se pudo arrancar ngrok (" + configuracion.ngrokComando() + "): " + e.getMessage(), e);
        }
    }

    // Lanza un proceso que sigue funcionando aunque se cierre el panel, con su salida en logs/<nombre>.log
    private void lanzar(List<String> comando, Path carpeta, String nombre) throws IOException {
        Files.createDirectories(archivo(nombre + ".log").getParent());
        Process proceso = new ProcessBuilder(comando)
                .directory(carpeta.toFile())
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.to(archivo(nombre + ".log").toFile()))
                .start();
        Files.writeString(archivo(nombre + ".pid"), Long.toString(proceso.pid()));
    }

    private Optional<HttpResponse<Void>> consultar(String url) {
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(urlVersion(url)))
                    .timeout(ESPERA_COMPROBACION)
                    .GET()
                    .build();
            return Optional.of(http.send(peticion, HttpResponse.BodyHandlers.discarding()));
        } catch (IOException | IllegalArgumentException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    private static boolean pararProceso(Path pid) throws IOException {
        Optional<ProcessHandle> proceso = procesoDe(pid);
        Files.deleteIfExists(pid);
        if (proceso.isEmpty()) return false;
        ProcessHandle handle = proceso.get();
        handle.destroy();
        try {
            handle.onExit().get(15, TimeUnit.SECONDS);
        } catch (Exception e) {
            handle.destroyForcibly();
        }
        return true;
    }

    private static Optional<ProcessHandle> procesoDe(Path pid) throws IOException {
        if (!Files.exists(pid)) return Optional.empty();
        try {
            return ProcessHandle.of(Long.parseLong(Files.readString(pid).trim())).filter(ProcessHandle::isAlive);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static List<String> ultimasDe(Path log, int cuantas) throws IOException {
        if (!Files.exists(log)) return List.of();
        String texto = new String(Files.readAllBytes(log), StandardCharsets.UTF_8);
        return ultimas(Arrays.asList(texto.split("\\R")), cuantas);
    }

    private Path carpetaApi() {
        return Path.of(configuracion.carpetaApi()).toAbsolutePath().normalize();
    }

    private Path archivo(String nombre) {
        return carpetaApi().resolve("logs").resolve(nombre);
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
