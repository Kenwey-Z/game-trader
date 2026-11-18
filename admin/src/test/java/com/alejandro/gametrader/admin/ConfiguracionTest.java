package com.alejandro.gametrader.admin;

import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** La configuración se toma de config.properties y, si falta algún dato, de las variables de entorno */
class ConfiguracionTest {

    @Test
    void elArchivoMandaSobreLasVariablesDeEntorno() {
        Properties archivo = new Properties();
        archivo.setProperty("db.puerto", "3310");
        archivo.setProperty("idioma", "gl");

        Configuracion configuracion = Configuracion.desde(archivo, Map.of("DB_PORT", "3307", "DB_PASSWORD", "secreta"));

        assertEquals(3310, configuracion.puerto());
        assertEquals("secreta", configuracion.contrasena());
        assertEquals(Locale.forLanguageTag("gl"), configuracion.idioma());
    }

    @Test
    void sinNadaSeUsanLosValoresDelEntornoDeDesarrollo() {
        Configuracion configuracion = Configuracion.desde(new Properties(), Map.of());

        assertEquals("jdbc:mysql://localhost:3307/game_trader?allowPublicKeyRetrieval=true&useSSL=false&characterEncoding=UTF-8&rewriteBatchedStatements=true",
                configuracion.urlJdbc());
        assertEquals("root", configuracion.usuario());
    }
}
