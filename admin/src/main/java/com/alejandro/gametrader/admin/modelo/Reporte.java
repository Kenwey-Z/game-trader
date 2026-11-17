package com.alejandro.gametrader.admin.modelo;

import java.time.LocalDateTime;

/**
 * Una fila de la tabla de tickets: un reporte con su autor y de qué trata (el anuncio y su vendedor, o el
 * usuario reportado). Los ids sirven para las acciones rápidas (bloquear o retirar).
 */
public record Reporte(
        long id,
        String tipo,
        String categoria,
        String asunto,
        String descripcion,
        String estado,
        String notaInterna,
        // Lo que le contesta el soporte a quien lo reportó (la nota interna no la ve)
        String respuesta,
        LocalDateTime fecha,
        long autorId,
        String autor,
        Long anuncioId,
        String anuncioTitulo,
        Long vendedorId,
        Long usuarioReportadoId,
        String usuarioReportado,
        int fotos) {

    public static final String TIPO_ANUNCIO = "ANUNCIO";
    public static final String TIPO_USUARIO = "USUARIO";

    /** De qué trata, para la tabla: el título del anuncio o el @usuario reportado. Vacío en los de la app. */
    public String sobre() {
        if (TIPO_ANUNCIO.equals(tipo) && anuncioTitulo != null) return anuncioTitulo;
        if (TIPO_USUARIO.equals(tipo) && usuarioReportado != null) return "@" + usuarioReportado;
        return "";
    }

    /** A quién se bloquea con la acción rápida: el usuario reportado, o el vendedor del anuncio reportado. */
    public Long usuarioABloquear() {
        if (TIPO_USUARIO.equals(tipo)) return usuarioReportadoId;
        if (TIPO_ANUNCIO.equals(tipo)) return vendedorId;
        return null;
    }
}
