package com.alejandro.gametrader.admin.catalogo;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Búsqueda de carátulas en libretro-thumbnails (con una "GitHub" falsa) y su paso a JPG de 300 px. */
class CaratulasTest {

    private static byte[] png(int ancho, int alto) throws Exception {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB), "png", salida);
        return salida.toByteArray();
    }

    // Una GitHub falsa con los archivos que se le den; lo demás no existe (404)
    private static Caratulas conArchivos(Map<String, byte[]> archivos) {
        return new Caratulas(url -> archivos.get(url));
    }

    @Test
    void elNombreDeArchivoCambiaLosCaracteresQueNoAdmiteWindows() {
        assertEquals("Mario _ Wario (Japan)", Caratulas.nombreArchivo("Mario & Wario (Japan)"));
        assertEquals("Pac-Man_ Ms (USA)", Caratulas.nombreArchivo("Pac-Man: Ms (USA)"));
    }

    @Test
    void laUrlLlevaElNombreCodificado() {
        assertEquals("https://raw.githubusercontent.com/libretro-thumbnails/Sony_-_PlayStation/master/Named_Boxarts/Final%20Fantasy%20VII%20%28Europe%29.png",
                Caratulas.url("Sony_-_PlayStation", "Final Fantasy VII (Europe).png"));
    }

    @Test
    void siNoEstaElPrimerNombreSePruebaElSiguiente() throws Exception {
        byte[] imagen = png(10, 10);
        Map<String, byte[]> archivos = new HashMap<>();
        archivos.put(Caratulas.url("R", "Mario (USA) (Rev 1).png"), imagen);

        byte[] encontrada = conArchivos(archivos).buscar("R", List.of("Mario (USA)", "Mario (USA) (Rev 1)"));

        assertArrayEquals(imagen, encontrada);
    }

    @Test
    void unEnlaceSimbolicoLlevaALaCaratulaDeOtroNombre() throws Exception {
        byte[] imagen = png(10, 10);
        Map<String, byte[]> archivos = new HashMap<>();
        archivos.put(Caratulas.url("R", "Zelda (Europe).png"), "Zelda (USA, Europe).png".getBytes(StandardCharsets.UTF_8));
        archivos.put(Caratulas.url("R", "Zelda (USA, Europe).png"), imagen);

        assertArrayEquals(imagen, conArchivos(archivos).buscar("R", List.of("Zelda (Europe)")));
    }

    @Test
    void siNoHayNingunaDevuelveNull() throws Exception {
        assertNull(conArchivos(Map.of()).buscar("R", List.of("Nada (USA)")));
    }

    @Test
    void laCaratulaSeReduceA300PixelesYPasaAJpg() throws Exception {
        byte[] jpg = Redimensionador.aJpg(png(600, 840));

        BufferedImage leida = ImageIO.read(new ByteArrayInputStream(jpg));
        assertEquals(300, leida.getWidth());
        assertEquals(420, leida.getHeight());
        assertTrue(jpg[0] == (byte) 0xFF && jpg[1] == (byte) 0xD8, "Tiene que empezar con la firma de un JPG");
    }

    @Test
    void unaCaratulaPequenaNoSeAgranda() throws Exception {
        BufferedImage leida = ImageIO.read(new ByteArrayInputStream(Redimensionador.aJpg(png(200, 280))));
        assertEquals(200, leida.getWidth());
    }

    @Test
    void laUrlDeLaListaEsLaDeLibretroDatabase() {
        assertEquals("https://raw.githubusercontent.com/libretro/libretro-database/master/metadat/no-intro/Nintendo%20-%20Game%20Boy.dat",
                ImportadorCatalogo.urlLista("no-intro/Nintendo - Game Boy"));
    }
}
