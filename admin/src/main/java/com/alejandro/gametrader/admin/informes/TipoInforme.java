package com.alejandro.gametrader.admin.informes;

/** Los informes que se pueden sacar en PDF. Cada uno tiene su plantilla en resources/informes/<archivo>.jrxml */
public enum TipoInforme {
    USUARIOS("usuarios", "informes.usuarios"),
    PLATAFORMAS("anuncios_plataforma", "informes.plataformas"),
    VENTAS("ventas", "informes.ventas");

    private final String archivo;
    private final String claveTexto;

    TipoInforme(String archivo, String claveTexto) {
        this.archivo = archivo;
        this.claveTexto = claveTexto;
    }

    public String archivo() {
        return archivo;
    }

    /** Clave en textos.properties del nombre del informe, para el botón */
    public String claveTexto() {
        return claveTexto;
    }
}
