package com.alejandro.gametrader.admin.datos;

import com.sun.jna.platform.win32.Crypt32Util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

/**
 * Recuerda la sesión del administrador durante 3 días, para no pedir la contraseña cada vez que se abre el panel.
 * Solo se guarda qué administrador entró y cuándo, cifrado con la cuenta de Windows (DPAPI): otro usuario del
 * ordenador, o alguien que copie el archivo, no puede leerlo ni fabricar uno. Al volver a abrir el panel se comprueba
 * en la base de datos que sigue siendo administrador, que no está bloqueado y que no ha cambiado la contraseña.
 */
public class SesionGuardada {

    public static final Duration DURACION = Duration.ofDays(3);

    /** Lo que se guarda: quién entró y cuándo. */
    public record Datos(long adminId, Instant creada) {
    }

    private final Path archivo;

    public SesionGuardada() {
        this(carpetaDatos().resolve("gestion-sesion.dat"));
    }

    SesionGuardada(Path archivo) {
        this.archivo = archivo;
    }

    /** Guarda la sesión. Si no se puede (fuera de Windows, o sin permiso), no pasa nada: se pedirá entrar otra vez. */
    public void guardar(long adminId, Instant ahora) {
        if (!esWindows()) return;
        try {
            byte[] cifrado = Crypt32Util.cryptProtectData(codificar(adminId, ahora).getBytes(StandardCharsets.UTF_8));
            Files.createDirectories(archivo.getParent());
            Files.writeString(archivo, Base64.getEncoder().encodeToString(cifrado));
        } catch (IOException | RuntimeException e) {
            borrar();
        }
    }

    /** La sesión guardada, si existe, se puede descifrar y no ha caducado. */
    public Optional<Datos> leer(Instant ahora) {
        if (!esWindows() || !Files.exists(archivo)) return Optional.empty();
        try {
            byte[] cifrado = Base64.getDecoder().decode(Files.readString(archivo).trim());
            String texto = new String(Crypt32Util.cryptUnprotectData(cifrado), StandardCharsets.UTF_8);
            Optional<Datos> datos = decodificar(texto, ahora);
            if (datos.isEmpty()) borrar();
            return datos;
        } catch (IOException | RuntimeException e) {
            // Archivo estropeado o de otra cuenta de Windows: se ignora y se pide entrar
            borrar();
            return Optional.empty();
        }
    }

    /** Olvida la sesión (al cerrar sesión, o si ya no vale). */
    public void borrar() {
        try {
            Files.deleteIfExists(archivo);
        } catch (IOException ignorado) {
            // Si no se puede borrar, al caducar dejará de valer igualmente
        }
    }

    // ---------- Partes separadas para poder probarlas sin cifrar ----------

    static String codificar(long adminId, Instant creada) {
        return adminId + ";" + creada.getEpochSecond();
    }

    /** Lee "id;segundos". Vacío si el formato no es ese, si es del futuro o si han pasado más de 3 días. */
    static Optional<Datos> decodificar(String texto, Instant ahora) {
        String[] partes = texto == null ? new String[0] : texto.trim().split(";");
        if (partes.length != 2) return Optional.empty();
        try {
            Datos datos = new Datos(Long.parseLong(partes[0]), Instant.ofEpochSecond(Long.parseLong(partes[1])));
            boolean vigente = !datos.creada().isAfter(ahora) && datos.creada().plus(DURACION).isAfter(ahora);
            return vigente ? Optional.of(datos) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static boolean esWindows() {
        return System.getProperty("os.name", "").startsWith("Windows");
    }

    // La misma carpeta que usa la app de escritorio: %APPDATA%\GameTrader
    private static Path carpetaDatos() {
        String appData = System.getenv("APPDATA");
        Path base = appData == null || appData.isBlank() ? Path.of(System.getProperty("user.home")) : Path.of(appData);
        return base.resolve("GameTrader");
    }
}
