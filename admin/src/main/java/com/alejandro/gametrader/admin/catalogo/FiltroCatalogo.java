package com.alejandro.gametrader.admin.catalogo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Convierte las entradas de una lista de No-Intro o Redump en los juegos del catálogo, con estas reglas:
 * <ul>
 *   <li>Solo lanzamientos comerciales: fuera prototipos, betas, demos, hacks, piratas, sin licencia, BIOS y
 *       reediciones digitales o en recopilatorios (Virtual Console, Switch Online, minis...).</li>
 *   <li>El título es el nombre sin las etiquetas entre paréntesis: "Super Mario Bros. 3 (USA) (Rev 1)" es
 *       "Super Mario Bros. 3".</li>
 *   <li>Un juego por región: "(USA, Europe)" da dos, NTSC-U y PAL, porque para un coleccionista son copias distintas.
 *       Las regiones que no interesan a la app (China, Taiwán, Corea, Brasil...) se quedan fuera.</li>
 *   <li>Las revisiones y los discos de un mismo juego cuentan una vez: se guarda el primero, y los demás nombres
 *       quedan como alternativas para buscar su carátula.</li>
 * </ul>
 */
public final class FiltroCatalogo {

    /** Un juego del catálogo antes de guardarlo. nombresOriginales tiene primero el que se guarda en la base de datos. */
    public record JuegoImportado(String titulo, RegionJuego region, String codigoSerie, List<String> nombresOriginales) {
        public String nombreOriginal() {
            return nombresOriginales.get(0);
        }
    }

    // Palabras que, en cualquier parte de una etiqueta entre paréntesis, delatan algo que no es un lanzamiento comercial
    // en caja: prototipos y demos, copias sin licencia o de aficionados, y reediciones digitales, en recopilatorios o en
    // consolas mini ("(Early Days Collection)", "(NES Conversion)", "(Sega Channel)"...), o contenido descargable
    // ("(DS Broadcast)", "(DLC)", "(Theme)"...)
    private static final Pattern NO_COMERCIAL = Pattern.compile(
            "\\([^)]*\\b(Proto|Beta|Demo|Sample|Unl|Pirate|Hack|Aftermarket|Program|Kiosk|Debug|Promo|Test|Pre-Production"
                    + "|Homebrew|Competition|Virtual Console|Switch|Arcade|Mini|Evercade|Retro-Bit|Steam|Wii|GameCube"
                    + "|Collection|Limited Run|e-Reader|Rental|Alt|Otameshi|Taikenban|Tentou|Conversion|Digital"
                    + "|Sega Channel|LodgeNet|Byte-Off|Extract|Atari Flashback|Mega Drive \\d|Animal Crossing|GBA Jam"
                    + "|NESDev|Kaiser|DS Broadcast|DLC|Theme|Avatar|Trial)\\b[^)]*\\)");

    // El largo de la columna titulo de juego_catalogo (y de producto)
    static final int LARGO_MAXIMO_TITULO = 150;

    // La etiqueta de regiones: palabras con mayúscula separadas por ", " ("USA, Europe"). Las de idiomas ("En,Fr")
    // van sin espacio y las de revisión o disco llevan números, así que no encajan
    private static final Pattern REGIONES = Pattern.compile("\\(([A-Z][A-Za-z]+(?:, [A-Z][A-Za-z]+)*)\\)");

    private static final Set<String> PAISES_PAL = Set.of(
            "Europe", "Germany", "France", "UK", "Italy", "Netherlands", "Sweden", "Australia", "Scandinavia",
            "Portugal", "Denmark", "Finland", "Norway", "Austria", "Belgium", "Switzerland", "Greece", "Poland", "Russia");

    private FiltroCatalogo() {
    }

    public static List<JuegoImportado> filtrar(List<LectorDat.EntradaDat> entradas) {
        Map<String, JuegoImportado> porClave = new LinkedHashMap<>();
        for (LectorDat.EntradaDat entrada : entradas) {
            String nombre = entrada.nombre();
            // Se miran también los nombres de sus archivos: a veces solo ellos llevan "(Aftermarket) (Unl)"
            if (nombre.startsWith("[BIOS]") || NO_COMERCIAL.matcher(nombre + " " + entrada.archivos()).find()) continue;
            String titulo = titulo(nombre);
            // Un título más largo que la columna de la base de datos no es un juego en caja (son contenidos descargables)
            if (titulo.isEmpty() || titulo.length() > LARGO_MAXIMO_TITULO) continue;
            for (RegionJuego region : regiones(nombre)) {
                String clave = titulo + "|" + region;
                JuegoImportado existente = porClave.get(clave);
                if (existente == null) {
                    List<String> nombres = new ArrayList<>();
                    nombres.add(nombre);
                    porClave.put(clave, new JuegoImportado(titulo, region, serieLimpia(entrada.serie()), nombres));
                } else if (!existente.nombresOriginales().contains(nombre)) {
                    existente.nombresOriginales().add(nombre);
                }
            }
        }
        return new ArrayList<>(porClave.values());
    }

    // El artículo que No-Intro pone al final del título, antes del subtítulo si lo hay: "Legend of Zelda, The - A
    // Link to the Past"
    private static final Pattern ARTICULO_AL_FINAL = Pattern.compile("^(.+?), (The|A|An)( - .*)?$");

    // El nombre sin las etiquetas (todo lo que hay antes del primer " (") y con el artículo delante, como se escribe:
    // "Legend of Zelda, The - A Link to the Past (USA)" es "The Legend of Zelda - A Link to the Past"
    static String titulo(String nombre) {
        int parentesis = nombre.indexOf(" (");
        String titulo = (parentesis < 0 ? nombre : nombre.substring(0, parentesis)).strip();
        Matcher articulo = ARTICULO_AL_FINAL.matcher(titulo);
        if (articulo.matches()) {
            String subtitulo = articulo.group(3) == null ? "" : articulo.group(3);
            titulo = articulo.group(2) + " " + articulo.group(1) + subtitulo;
        }
        return titulo;
    }

    // Las regiones de la app que aparecen en el nombre, sin repetir. "(World)" es OTRA; los países que no son de
    // ninguna de las regiones de la app no dan ninguna
    static List<RegionJuego> regiones(String nombre) {
        List<RegionJuego> resultado = new ArrayList<>();
        Matcher m = REGIONES.matcher(nombre);
        if (!m.find()) return resultado;
        for (String pais : m.group(1).split(", ")) {
            RegionJuego region = region(pais);
            if (region != null && !resultado.contains(region)) resultado.add(region);
        }
        return resultado;
    }

    static RegionJuego region(String pais) {
        if (pais.equals("Spain")) return RegionJuego.PAL_ESP;
        if (PAISES_PAL.contains(pais)) return RegionJuego.PAL;
        if (pais.equals("USA") || pais.equals("Canada")) return RegionJuego.NTSC_U;
        if (pais.equals("Japan")) return RegionJuego.NTSC_J;
        if (pais.equals("World")) return RegionJuego.OTRA;
        return null;
    }

    // Algunos discos traen varios códigos ("SLUS-00594, SLUS-00595"): se guarda el primero
    private static String serieLimpia(String serie) {
        if (serie == null || serie.isBlank()) return null;
        String primera = serie.split(",")[0].strip();
        return primera.length() > 60 ? primera.substring(0, 60) : primera;
    }
}
