package com.alejandro.gametrader.admin.catalogo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Importa el catálogo de juegos: por cada plataforma de catalogo/plataformas.txt descarga su lista de libretro,
 * la filtra (ver FiltroCatalogo), guarda los juegos y, para los que aún no tienen, descarga su carátula, la reduce
 * y la guarda en la base de datos. Se puede repetir: los juegos que ya están se actualizan y las carátulas que ya
 * están no se vuelven a descargar. Va aparte de la API: la API solo lee el catálogo.
 */
public class ImportadorCatalogo {

    /** Una plataforma que se importa: su nombre en la base de datos, su lista de libretro y su repositorio de carátulas. */
    public record Plataforma(String nombreBd, String lista, String repositorioCaratulas) {
    }

    // Descargas de carátulas a la vez: suficientes para ir rápido sin abusar de GitHub
    private static final int DESCARGAS_A_LA_VEZ = 6;
    private static final String BASE_LISTAS = "https://raw.githubusercontent.com/libretro/libretro-database/master/metadat/";

    private final CatalogoDAO dao;
    private final Caratulas.Descargador descargador;
    private final PrintStream salida;

    public ImportadorCatalogo(CatalogoDAO dao, Caratulas.Descargador descargador, PrintStream salida) {
        this.dao = dao;
        this.descargador = descargador;
        this.salida = salida;
    }

    /** Las plataformas de catalogo/plataformas.txt (las líneas que empiezan por # son comentarios). */
    public static List<Plataforma> plataformas() throws IOException {
        List<Plataforma> plataformas = new ArrayList<>();
        try (InputStream archivo = ImportadorCatalogo.class.getResourceAsStream("/catalogo/plataformas.txt");
             BufferedReader lector = new BufferedReader(new InputStreamReader(archivo, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = lector.readLine()) != null) {
                if (linea.isBlank() || linea.startsWith("#")) continue;
                String[] partes = linea.split("\\|");
                plataformas.add(new Plataforma(partes[0].strip(), partes[1].strip(), partes[2].strip()));
            }
        }
        return plataformas;
    }

    /**
     * Importa una plataforma. Con limite > 0 solo importa los primeros juegos (para probar), y con conCaratulas a
     * false solo los datos, sin descargar imágenes.
     */
    public void importar(Plataforma plataforma, int limite, boolean conCaratulas) throws Exception {
        Long plataformaId = dao.idPlataforma(plataforma.nombreBd());
        if (plataformaId == null) {
            salida.println("× " + plataforma.nombreBd() + ": no está en la tabla plataforma, se salta");
            return;
        }
        byte[] lista = descargador.descargar(urlLista(plataforma.lista()));
        if (lista == null) throw new IOException("No se encuentra la lista " + plataforma.lista());
        List<FiltroCatalogo.JuegoImportado> juegos = FiltroCatalogo.filtrar(LectorDat.leer(new String(lista, StandardCharsets.UTF_8)));
        if (limite > 0 && juegos.size() > limite) juegos = juegos.subList(0, limite);
        Map<String, Long> ids = dao.guardarJuegos(plataformaId, juegos);
        salida.println("· " + plataforma.nombreBd() + ": " + juegos.size() + " juegos guardados");
        // Solo con la lista entera: con un límite, los demás juegos no se han mirado y no hay que borrarlos. Y si la lista
        // nueva tiene menos de la mitad de los juegos que ya había, algo raro ha pasado (una descarga cortada, un cambio
        // de formato): no se borra nada
        if (limite == 0 && juegos.size() * 2 >= ids.size()) {
            List<String> validas = juegos.stream().map(j -> CatalogoDAO.clave(j.titulo(), j.region().name())).toList();
            int borrados = dao.borrarSobrantes(ids, validas);
            if (borrados > 0) salida.println("  " + borrados + " juegos que ya no cumplen las reglas, borrados");
        }
        if (conCaratulas) importarCaratulas(plataforma, plataformaId, juegos, ids);
    }

    private void importarCaratulas(Plataforma plataforma, long plataformaId, List<FiltroCatalogo.JuegoImportado> juegos,
                                   Map<String, Long> ids) throws Exception {
        Set<Long> yaTienen = dao.conCaratula(plataformaId);
        Caratulas caratulas = new Caratulas(descargador);
        AtomicInteger hechas = new AtomicInteger();
        AtomicInteger sinCaratula = new AtomicInteger();
        AtomicInteger errores = new AtomicInteger();
        List<FiltroCatalogo.JuegoImportado> pendientes = juegos.stream()
                .filter(j -> !yaTienen.contains(ids.get(CatalogoDAO.clave(j.titulo(), j.region().name()))))
                .toList();
        salida.println("  " + pendientes.size() + " carátulas por descargar (" + yaTienen.size() + " ya estaban)");

        ExecutorService hilos = Executors.newFixedThreadPool(DESCARGAS_A_LA_VEZ);
        for (FiltroCatalogo.JuegoImportado juego : pendientes) {
            hilos.submit(() -> {
                try {
                    byte[] png = caratulas.buscar(plataforma.repositorioCaratulas(), juego.nombresOriginales());
                    if (png == null) {
                        sinCaratula.incrementAndGet();
                    } else {
                        dao.guardarCaratula(ids.get(CatalogoDAO.clave(juego.titulo(), juego.region().name())), Redimensionador.aJpg(png));
                    }
                } catch (Exception e) {
                    // Un fallo en una carátula no para la importación: se apunta y se sigue. Repetir la importación
                    // vuelve a intentar las que falten
                    errores.incrementAndGet();
                    salida.println("  ! " + juego.nombreOriginal() + ": " + e.getMessage());
                }
                int n = hechas.incrementAndGet();
                if (n % 200 == 0) salida.println("  " + n + " / " + pendientes.size());
            });
        }
        hilos.shutdown();
        hilos.awaitTermination(12, TimeUnit.HOURS);
        salida.println("  carátulas: " + (pendientes.size() - sinCaratula.get() - errores.get()) + " guardadas, "
                + sinCaratula.get() + " no existen en libretro, " + errores.get() + " con error");
    }

    static String urlLista(String lista) {
        return BASE_LISTAS + URLEncoder.encode(lista + ".dat", StandardCharsets.UTF_8).replace("+", "%20").replace("%2F", "/");
    }
}
