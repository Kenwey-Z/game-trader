package com.alejandro.gametrader.admin.catalogo;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

/**
 * Busca la carátula de un juego en los repositorios libretro-thumbnails de GitHub (carpeta Named_Boxarts). Cada
 * carátula se llama como el juego en la lista de No-Intro o Redump, cambiando los caracteres que no admite un nombre
 * de archivo por "_". Algunas son enlaces simbólicos a otra (dos regiones con la misma caja): el archivo trae solo el
 * nombre de la otra, y se descarga esa.
 */
public class Caratulas {

    /** Pide un archivo por HTTP. Devuelve null si no existe (404). Las pruebas lo sustituyen por uno falso. */
    @FunctionalInterface
    public interface Descargador {
        byte[] descargar(String url) throws IOException;
    }

    private static final String BASE = "https://raw.githubusercontent.com/libretro-thumbnails/";
    private static final byte[] FIRMA_PNG = {(byte) 0x89, 'P', 'N', 'G'};
    // Un enlace simbólico es un archivo de texto corto con el nombre del destino
    private static final int TAMANO_MAXIMO_ENLACE = 512;

    private final Descargador descargador;

    public Caratulas(Descargador descargador) {
        this.descargador = descargador;
    }

    /** Prueba los nombres del juego en orden y devuelve el PNG de la primera carátula que exista, o null si no hay. */
    public byte[] buscar(String repositorio, List<String> nombres) throws IOException {
        for (String nombre : nombres) {
            byte[] png = descargar(repositorio, nombreArchivo(nombre) + ".png");
            if (png != null) return png;
        }
        return null;
    }

    private byte[] descargar(String repositorio, String archivo) throws IOException {
        byte[] datos = descargador.descargar(url(repositorio, archivo));
        if (datos == null || esPng(datos)) return datos;
        if (datos.length <= TAMANO_MAXIMO_ENLACE) {
            // Enlace simbólico: el destino está en la misma carpeta (a veces con la ruta delante)
            String destino = new String(datos, StandardCharsets.UTF_8).strip();
            destino = destino.substring(destino.lastIndexOf('/') + 1);
            byte[] enlazado = descargador.descargar(url(repositorio, destino));
            return enlazado != null && esPng(enlazado) ? enlazado : null;
        }
        return null;
    }

    static String url(String repositorio, String archivo) {
        String codificado = URLEncoder.encode(archivo, StandardCharsets.UTF_8).replace("+", "%20");
        return BASE + repositorio + "/master/Named_Boxarts/" + codificado;
    }

    /** El nombre de archivo de libretro: los caracteres &*\/:`<>?\| se cambian por "_". */
    static String nombreArchivo(String nombre) {
        return nombre.replaceAll("[&*/:`<>?\\\\|]", "_");
    }

    static boolean esPng(byte[] datos) {
        if (datos.length < FIRMA_PNG.length) return false;
        for (int i = 0; i < FIRMA_PNG.length; i++) if (datos[i] != FIRMA_PNG[i]) return false;
        return true;
    }

    /**
     * Descargador de verdad, con el cliente HTTP de Java. Si GitHub pide que se espere (429) o falla un momento, lo
     * vuelve a intentar unas cuantas veces, esperando cada vez más.
     */
    public static Descargador porHttp() {
        HttpClient cliente = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        return url -> {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(60))
                    .header("User-Agent", "GameTrader-Importador")
                    .build();
            for (int intento = 1; ; intento++) {
                try {
                    HttpResponse<byte[]> respuesta = cliente.send(peticion, HttpResponse.BodyHandlers.ofByteArray());
                    int estado = respuesta.statusCode();
                    if (estado == 200) return respuesta.body();
                    if (estado == 404) return null;
                    if (intento >= 5) throw new IOException("GitHub respondió " + estado + " a " + url);
                } catch (IOException e) {
                    if (intento >= 5) throw e;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Importación interrumpida", e);
                }
                esperar(intento);
            }
        };
    }

    private static void esperar(int intento) throws IOException {
        try {
            Thread.sleep(2000L * intento * intento);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Importación interrumpida", e);
        }
    }
}
