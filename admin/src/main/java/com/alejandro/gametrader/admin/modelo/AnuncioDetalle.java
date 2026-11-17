package com.alejandro.gametrader.admin.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Todo lo de un anuncio para verlo en su ficha: sus datos, sus fotos (nombres de archivo) y su vendedor. */
public record AnuncioDetalle(
        long id,
        String titulo,
        String tipo,
        String plataforma,
        String modelo,
        BigDecimal precio,
        String conservacion,
        boolean incluyeCaja,
        boolean incluyeManual,
        String descripcion,
        String estado,
        LocalDateTime fechaPublicacion,
        long vendedorId,
        String vendedor,
        String vendedorUsuario,
        // Si el vendedor tiene ahora alguna sanción (bloqueado o sin publicar)
        boolean vendedorSancionado,
        List<String> fotos) {
}
