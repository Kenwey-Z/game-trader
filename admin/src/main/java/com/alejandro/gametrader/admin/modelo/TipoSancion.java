package com.alejandro.gametrader.admin.modelo;

/**
 * Las dos sanciones que puede poner el administrador, con la acción con la que se apuntan en el registro de
 * moderación al ponerlas y al quitarlas.
 */
public enum TipoSancion {
    // No puede entrar en la app
    SIN_ENTRAR("BLOQUEAR_USUARIO", "DESBLOQUEAR_USUARIO"),
    // Puede entrar, pero no publicar anuncios
    SIN_PUBLICAR("LIMITAR_PUBLICAR", "PERMITIR_PUBLICAR");

    private final String accionPoner;
    private final String accionQuitar;

    TipoSancion(String accionPoner, String accionQuitar) {
        this.accionPoner = accionPoner;
        this.accionQuitar = accionQuitar;
    }

    public String accionPoner() {
        return accionPoner;
    }

    public String accionQuitar() {
        return accionQuitar;
    }
}
