package com.alejandro.gametrader.api.dto

import com.alejandro.gametrader.api.model.Anuncio
import com.alejandro.gametrader.api.model.ElementoBiblioteca
import com.alejandro.gametrader.api.model.ValoracionBiblioteca
import com.alejandro.gametrader.api.model.EstadoOferta
import com.alejandro.gametrader.api.model.Foto
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.model.Resena
import com.alejandro.gametrader.api.model.OrigenOferta
import com.alejandro.gametrader.api.model.Plataforma
import com.alejandro.gametrader.api.model.Producto
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.model.titulo
import com.alejandro.gametrader.api.model.vendedor

// Conversión de entidades a DTO. Se llaman siempre dentro de una transacción,
// porque las relaciones se cargan bajo demanda (LAZY).

fun Usuario.toResponse() = UsuarioResponse(
    id = id!!,
    nombre = nombre,
    email = email,
    ciudad = ciudad,
    rol = rol,
    fechaRegistro = fechaRegistro,
    aceptaOfertasBiblioteca = aceptaOfertasBiblioteca,
    biografia = biografia,
    fotoUrl = urlFotoPerfil(),
)

// La foto de perfil se descarga por el id del usuario. Lleva la versión del archivo para que la caché
// de la app no siga enseñando la anterior cuando se cambia
fun Usuario.urlFotoPerfil(): String? = foto?.let { "/api/usuarios/${id!!}/foto?v=${it.substringBefore('.').take(8)}" }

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

// El email de comprador y vendedor solo se incluye si la oferta está aceptada
fun Oferta.toResponse(): OfertaResponse {
    val aceptada = estado == EstadoOferta.ACEPTADA
    val vendedor = this.vendedor
    return OfertaResponse(
        id = id!!,
        origen = if (anuncio != null) OrigenOferta.ANUNCIO else OrigenOferta.BIBLIOTECA,
        anuncioId = anuncio?.id,
        elementoBibliotecaId = elementoBiblioteca?.id,
        titulo = titulo,
        precioAnuncio = anuncio?.precio,
        estadoAnuncio = anuncio?.estado,
        importe = importe,
        estado = estado,
        fecha = fecha,
        comprador = ContactoResponse(comprador.id!!, comprador.nombre, if (aceptada) comprador.email else null),
        vendedor = ContactoResponse(vendedor.id!!, vendedor.nombre, if (aceptada) vendedor.email else null),
    )
}

// La foto de un objeto de biblioteca se descarga por el id del objeto (cada objeto tiene como mucho una)
fun ElementoBiblioteca.toResponse() = ElementoBibliotecaResponse(
    id = id!!,
    titulo = producto.titulo,
    tipo = producto.tipo,
    plataformaId = producto.plataforma.id!!,
    plataforma = producto.plataforma.nombre,
    conservacion = conservacion,
    incluyeCaja = incluyeCaja,
    incluyeManual = incluyeManual,
    comentario = comentario,
    fotoUrl = foto?.let { "/api/biblioteca/${id!!}/foto" },
    fechaAlta = fechaAlta,
    propietario = VendedorResponse(usuario.id!!, usuario.nombre, usuario.ciudad),
    propietarioAceptaOfertas = usuario.aceptaOfertasBiblioteca,
)

fun ValoracionBiblioteca.toResponse() = ValoracionResponse(
    id = id!!,
    autor = VendedorResponse(autor.id!!, autor.nombre, autor.ciudad),
    puntuacion = puntuacion,
    comentario = comentario,
    fecha = fecha,
)

fun Producto.aJuego() = JuegoResponse(
    productoId = id!!,
    titulo = titulo,
    tipo = tipo,
    plataformaId = plataforma.id!!,
    plataforma = plataforma.nombre,
)

fun Resena.toResponse() = ResenaResponse(
    id = id!!,
    juego = producto.aJuego(),
    puntuacion = puntuacion,
    texto = texto,
    fecha = fecha,
    autor = VendedorResponse(usuario.id!!, usuario.nombre, usuario.ciudad),
)
