package com.alejandro.gametrader.admin;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/**
 * Textos de la app en castellano (textos.properties) y gallego (textos_gl.properties). Ningún texto visible
 * está escrito en el código: igual que en la app móvil, todos salen de los recursos de idioma.
 */
public final class Textos {

    private static ResourceBundle textos = ResourceBundle.getBundle("textos");

    private Textos() {
    }

    public static void usarIdioma(Locale idioma) {
        Locale.setDefault(idioma);
        textos = ResourceBundle.getBundle("textos", idioma);
    }

    public static ResourceBundle recursos() {
        return textos;
    }

    /** El texto de esa clave, con sus datos ({0}, {1}...) ya puestos. */
    public static String t(String clave, Object... datos) {
        String texto = textos.getString(clave);
        return datos.length == 0 ? texto : MessageFormat.format(texto, datos);
    }
}
