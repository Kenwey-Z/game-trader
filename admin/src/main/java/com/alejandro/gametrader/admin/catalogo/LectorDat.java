package com.alejandro.gametrader.admin.catalogo;

import java.util.ArrayList;
import java.util.List;

/**
 * Lee una lista de juegos en el formato de clrmamepro, el que usan No-Intro y Redump en libretro-database. Cada juego
 * es un bloque {@code game ( ... )} con su {@code name} y, en los discos, su {@code serial}. El resto (las ROM, sus
 * tamaños y sumas de comprobación) no hace falta para el catálogo.
 */
public final class LectorDat {

    /**
     * Un juego tal como viene en la lista: su nombre completo, su código de serie (si lo tiene) y los nombres de sus
     * archivos, que a veces llevan etiquetas que el nombre del juego no lleva ("(Aftermarket) (Unl)").
     */
    public record EntradaDat(String nombre, String serie, String archivos) {
        public EntradaDat(String nombre, String serie) {
            this(nombre, serie, "");
        }
    }

    private LectorDat() {
    }

    public static List<EntradaDat> leer(String texto) {
        List<EntradaDat> entradas = new ArrayList<>();
        String nombre = null;
        String serie = null;
        StringBuilder archivos = new StringBuilder();
        boolean dentroDeJuego = false;
        for (String linea : texto.split("\r?\n")) {
            String limpia = linea.strip();
            if (limpia.startsWith("game (")) {
                dentroDeJuego = true;
                nombre = null;
                serie = null;
                archivos.setLength(0);
            } else if (dentroDeJuego && limpia.startsWith("name \"")) {
                nombre = entreComillas(limpia);
            } else if (dentroDeJuego && limpia.startsWith("serial \"")) {
                serie = entreComillas(limpia);
            } else if (dentroDeJuego && limpia.startsWith("rom ( name \"")) {
                archivos.append(nombreDeArchivo(limpia)).append(' ');
            } else if (dentroDeJuego && limpia.equals(")")) {
                if (nombre != null) entradas.add(new EntradaDat(nombre, serie, archivos.toString().strip()));
                dentroDeJuego = false;
            }
        }
        return entradas;
    }

    // rom ( name "Zelda II (World) (Aftermarket) (Unl).sfc" size ... ) -> el nombre del archivo, hasta su comilla de cierre
    private static String nombreDeArchivo(String linea) {
        int inicio = linea.indexOf('"') + 1;
        int fin = linea.indexOf('"', inicio);
        return fin > inicio ? linea.substring(inicio, fin) : "";
    }

    // name "Super Mario Bros. 3 (USA)" -> Super Mario Bros. 3 (USA)
    private static String entreComillas(String linea) {
        int inicio = linea.indexOf('"');
        int fin = linea.lastIndexOf('"');
        return fin > inicio ? linea.substring(inicio + 1, fin) : null;
    }
}
