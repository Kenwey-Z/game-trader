package com.alejandro.gametrader.admin.catalogo;

import com.alejandro.gametrader.admin.Configuracion;

import java.sql.DriverManager;
import java.util.List;

/**
 * Programa que lanza la importación del catálogo desde la línea de comandos, con la conexión de config.properties
 * (la misma que la app de gestión):
 * <pre>
 *   ./gradlew importarCatalogo                                  todas las plataformas, con carátulas
 *   ./gradlew importarCatalogo --args="--plataforma NES"        solo una
 *   ./gradlew importarCatalogo --args="--limite 20"             solo los 20 primeros juegos de cada una (para probar)
 *   ./gradlew importarCatalogo --args="--sin-caratulas"         solo los datos
 *   ./gradlew importarCatalogo --args="--bd otra_base_datos"    en otra base de datos del mismo servidor
 * </pre>
 */
public final class ImportarCatalogo {

    private ImportarCatalogo() {
    }

    public static void main(String[] args) throws Exception {
        String soloPlataforma = null;
        String baseDatos = "game_trader";
        int limite = 0;
        boolean conCaratulas = true;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--plataforma" -> soloPlataforma = args[++i];
                case "--limite" -> limite = Integer.parseInt(args[++i]);
                case "--sin-caratulas" -> conCaratulas = false;
                case "--bd" -> baseDatos = args[++i];
                default -> throw new IllegalArgumentException("Opción desconocida: " + args[i]);
            }
        }

        Configuracion configuracion = Configuracion.cargar();
        String url = configuracion.urlJdbc(baseDatos);
        CatalogoDAO dao = new CatalogoDAO(() -> DriverManager.getConnection(url, configuracion.usuario(), configuracion.contrasena()));
        ImportadorCatalogo importador = new ImportadorCatalogo(dao, Caratulas.porHttp(), System.out);

        List<ImportadorCatalogo.Plataforma> plataformas = ImportadorCatalogo.plataformas();
        long inicio = System.currentTimeMillis();
        for (ImportadorCatalogo.Plataforma plataforma : plataformas) {
            if (soloPlataforma != null && !plataforma.nombreBd().equalsIgnoreCase(soloPlataforma)) continue;
            importador.importar(plataforma, limite, conCaratulas);
        }
        System.out.printf("Terminado en %d min%n", (System.currentTimeMillis() - inicio) / 60000);
    }
}
