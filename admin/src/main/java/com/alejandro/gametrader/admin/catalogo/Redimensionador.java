package com.alejandro.gametrader.admin.catalogo;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * Reduce una carátula a {@value #ANCHO} píxeles de ancho (manteniendo la proporción) y la guarda como JPG. Así cada
 * una ocupa unos 30 KB en vez de unos 400 KB, y se ven igual de bien en las tarjetas de la app.
 */
public final class Redimensionador {

    public static final int ANCHO = 300;
    private static final float CALIDAD_JPG = 0.85f;

    private Redimensionador() {
    }

    public static byte[] aJpg(byte[] imagen) throws IOException {
        BufferedImage original = ImageIO.read(new ByteArrayInputStream(imagen));
        if (original == null) throw new IOException("La carátula no es una imagen");
        int ancho = Math.min(ANCHO, original.getWidth());
        int alto = Math.max(1, Math.round(original.getHeight() * (ancho / (float) original.getWidth())));

        // JPG no tiene transparencia: lo transparente del PNG se pinta en blanco
        BufferedImage reducida = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = reducida.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, ancho, alto);
        g.drawImage(original, 0, 0, ancho, alto, null);
        g.dispose();

        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam parametros = escritor.getDefaultWriteParam();
        parametros.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        parametros.setCompressionQuality(CALIDAD_JPG);
        try (ImageOutputStream destino = ImageIO.createImageOutputStream(salida)) {
            escritor.setOutput(destino);
            escritor.write(null, new IIOImage(reducida, null, null), parametros);
        } finally {
            escritor.dispose();
        }
        return salida.toByteArray();
    }
}
