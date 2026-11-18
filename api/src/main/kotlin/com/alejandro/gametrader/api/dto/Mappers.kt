package com.alejandro.gametrader.api.dto

import com.alejandro.gametrader.api.model.Anuncio
import com.alejandro.gametrader.api.model.ElementoBiblioteca
import com.alejandro.gametrader.api.model.Foto
import com.alejandro.gametrader.api.model.JuegoCatalogo
import com.alejandro.gametrader.api.model.completitud
import com.alejandro.gametrader.api.model.Oferta
import com.alejandro.gametrader.api.model.OrigenOferta
import com.alejandro.gametrader.api.model.Plataforma
import com.alejandro.gametrader.api.model.Producto
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.model.ValoracionBiblioteca
import com.alejandro.gametrader.api.model.titulo
import com.alejandro.gametrader.api.model.vendedor
import java.time.LocalDateTime

// Conversión de entidades a DTO. Se llaman siempre dentro de una transacción,
// porque las relaciones se cargan bajo demanda (LAZY).

// Lo que ven los demás de un usuario: nombre, ciudad y foto, nunca el email
fun Usuario.aResumen() = VendedorResponse(id!!, nombre, nombreUsuario, ciudad, fotoUrl())

// La foto de perfil se descarga por el id del usuario. El nombre del archivo va en la URL para que, al cambiar
// de foto, la URL cambie y el móvil no siga enseñando la antigua que tenía guardada
fun Usuario.fotoUrl(): String? = foto?.let { "/api/usuarios/${id!!}/foto?v=${it.substringBefore('.')}" }

fun Usuario.toResponse() = UsuarioResponse(
    id = id!!,
    nombre = nombre,
    nombreUsuario = nombreUsuario,
    email = email,
    ciudad = ciudad,
    fotoUrl = fotoUrl(),
    rol = rol,
    fechaRegistro = fechaRegistro,
    aceptaOfertasBiblioteca = aceptaOfertasBiblioteca,
    sinPublicar = !puedePublicar(),
    motivoSinPublicar = motivoSinPublicar.takeIf { !puedePublicar() },
    sinPublicarHasta = sinPublicarHasta.takeIf { !puedePublicar() },
    sinPublicarSegundos = sinPublicarHasta.takeIf { !puedePublicar() }
        ?.let { java.time.Duration.between(LocalDateTime.now(), it).seconds.coerceAtLeast(0) },
)

fun Plataforma.toResponse() = PlataformaResponse(
    id = id!!,
    nombre = nombre,
    fabricante = fabricante,
    anioLanzamiento = anioLanzamiento,
    modelos = modelos.map { ModeloResponse(it.id!!, it.nombre) },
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
    modeloId = modelo?.id,
    modelo = modelo?.nombre,
    descripcion = descripcion,
    precio = precio,
    conservacion = conservacion,
    incluyeCaja = incluyeCaja,
    incluyeManual = incluyeManual,
    estado = estado,
    fechaPublicacion = fechaPublicacion,
    fechaVenta = fechaVenta,
    vendedor = vendedor.aResumen(),
    fotos = fotos.sortedBy { it.posicion }.map { it.toResponse() },
    juego = juego?.toResponse(),
    region = region,
    incluyeInsertos = incluyeInsertos,
    completitud = completitud(conservacion, incluyeCaja, incluyeManual),
)

// Comprador y vendedor van sin email: si quieren ponerse de acuerdo, se escriben por el chat
fun Oferta.toResponse(): OfertaResponse {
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
        contraoferta = contraoferta,
        motivoCancelacion = motivoCancelacion,
        estado = estado,
        fecha = fecha,
        comprador = comprador.aResumen(),
        vendedor = vendedor.aResumen(),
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
    propietario = usuario.aResumen(),
    propietarioAceptaOfertas = usuario.aceptaOfertasBiblioteca,
    destacado = destacado,
    juego = juego?.toResponse(),
    region = region,
    incluyeInsertos = incluyeInsertos,
    completitud = completitud(conservacion, incluyeCaja, incluyeManual),
)

fun ValoracionBiblioteca.toResponse() = ValoracionResponse(
    id = id!!,
    autor = autor.aResumen(),
    puntuacion = puntuacion,
    comentario = comentario,
    fecha = fecha,
)

// La carátula se pide aparte a la API, y solo si el juego tiene
fun JuegoCatalogo.toResponse() = JuegoCatalogoResponse(
    id = id!!,
    titulo = titulo,
    plataformaId = plataforma.id!!,
    plataforma = plataforma.nombre,
    region = region,
    codigoSerie = codigoSerie,
    caratulaUrl = if (tieneCaratula) "/api/catalogo/juegos/${id!!}/caratula" else null,
)
