package com.alejandro.gametrader.api.dto

import com.alejandro.gametrader.api.model.Anuncio
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.model.Foto
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.model.OrigenOferta
import com.alejandro.gametrader.api.model.Plataforma
import com.alejandro.gametrader.api.model.Producto
import com.alejandro.gametrader.api.model.Usuario

// Conversión de entidades a DTO. Se llaman siempre dentro de una transacción,
// porque las relaciones se cargan bajo demanda (LAZY).

fun Usuario.toResponse() = UsuarioResponse(
    id = id!!,
    nombre = nombre,
    email = email,
    ciudad = ciudad,
    rol = rol,
    fechaRegistro = fechaRegistro,
)

fun Plataforma.toResponse() = PlataformaResponse(
    id = id!!,
    nombre = nombre,
    fabricante = fabricante,
    anioLanzamiento = anioLanzamiento,
)

fun Producto.toResponse() = ProductoResponse(
    id = id!!,
    titulo = titulo,
    tipo = tipo,
    plataformaId = plataforma.id!!,
    plataforma = plataforma.nombre,
)

fun Foto.toResponse() = FotoResponse(
    id = id!!,
    url = "/api/fotos/${id!!}",
    posicion = posicion,
)

fun Anuncio.toResponse() = AnuncioResponse(
    id = id!!,
    titulo = producto.titulo,
    tipo = producto.tipo,
    plataformaId = producto.plataforma.id!!,
    plataforma = producto.plataforma.nombre,
    descripcion = descripcion,
    precio = precio,
    conservacion = conservacion,
    incluyeCaja = incluyeCaja,
    incluyeManual = incluyeManual,
    estado = estado,
    fechaPublicacion = fechaPublicacion,
    fechaVenta = fechaVenta,
    vendedor = VendedorResponse(vendedor.id!!, vendedor.nombre, vendedor.ciudad),
    fotos = fotos.sortedBy { it.posicion }.map { it.toResponse() },
)

fun Oferta.toResponse(): OfertaResponse {
    val aceptada = estado == EstadoOferta.ACEPTADA
    val vendedor = anuncio.vendedor
    return OfertaResponse(
        id = id!!,
        origen = OrigenOferta.ANUNCIO,
        anuncioId = anuncio.id!!,
        elementoBibliotecaId = null,
        titulo = anuncio.producto.titulo,
        precioAnuncio = anuncio.precio,
        estadoAnuncio = anuncio.estado,
        importe = importe,
        estado = estado,
        fecha = fecha,
        comprador = ContactoResponse(comprador.id!!, comprador.nombre, if (aceptada) comprador.email else null),
        vendedor = ContactoResponse(vendedor.id!!, vendedor.nombre, if (aceptada) vendedor.email else null),
    )
}
