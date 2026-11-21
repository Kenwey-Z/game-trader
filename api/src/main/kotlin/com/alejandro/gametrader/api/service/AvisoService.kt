package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.AvisoResponse
import com.alejandro.gametrader.api.model.Anuncio
import com.alejandro.gametrader.api.model.Aviso
import com.alejandro.gametrader.api.model.ElementoBiblioteca
import com.alejandro.gametrader.api.model.TipoAviso
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.model.completitud
import com.alejandro.gametrader.api.repository.AvisoRepository
import com.alejandro.gametrader.api.repository.DeseoRepository
import com.alejandro.gametrader.api.repository.FavoritoRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

// Separa los dos datos del detalle de un aviso: el precio de antes y el de ahora (favorito que cambia de precio), o el
// id y el nombre del dueño (deseo en una biblioteca)
const val SEPARADOR_PRECIOS = ";"

// Avisos para los usuarios: los crean otros servicios (al cancelar una reserva, al publicar un anuncio o al cambiar
// su precio) y el usuario los ve en "Avisos". Al abrir la lista quedan como leídos
@Service
class AvisoService(
    private val avisoRepository: AvisoRepository,
    private val deseoRepository: DeseoRepository,
    private val favoritoRepository: FavoritoRepository,
) {

    @Transactional(readOnly = true)
    fun misAvisos(usuarioId: Long): List<AvisoResponse> =
        avisoRepository.findTop50ByUsuarioIdOrderByFechaDescIdDesc(usuarioId).map { it.aRespuesta() }

    @Transactional
    fun marcarLeidos(usuarioId: Long) {
        avisoRepository.marcarLeidos(usuarioId)
    }

    fun avisar(usuario: Usuario, tipo: TipoAviso, titulo: String, detalle: String? = null, anuncio: Anuncio? = null) {
        avisoRepository.save(Aviso(usuario = usuario, tipo = tipo, titulo = titulo, detalle = detalle, anuncio = anuncio))
    }

    // Avisa a quien tiene el producto del anuncio en su lista de deseos (menos al propio vendedor), si el anuncio cumple
    // sus condiciones. En el detalle va el precio. Se llama al publicar el anuncio, en su misma transacción
    fun avisarDeseos(anuncio: Anuncio) {
        val completitud = completitud(anuncio.conservacion, anuncio.incluyeCaja, anuncio.incluyeManual)
        deseoRepository.findDeQuienDesea(anuncio.producto.id!!)
            .filter { it.usuario.id != anuncio.vendedor.id && it.loCumple(anuncio.region, completitud, anuncio.precio) }
            .forEach { avisar(it.usuario, TipoAviso.DESEO_EN_VENTA, anuncio.producto.titulo, anuncio.precio.toPlainString(), anuncio) }
    }

    // Avisa a quien desea lo que alguien acaba de añadir a su biblioteca, si su dueño acepta ofertas y la copia cumple
    // las condiciones del deseo. En el detalle van el id y el nombre del dueño ("3;Marcos"), para abrir su biblioteca
    fun avisarDeseosEnBiblioteca(elemento: ElementoBiblioteca) {
        val dueno = elemento.usuario
        if (!dueno.aceptaOfertasBiblioteca) return
        val completitud = completitud(elemento.conservacion, elemento.incluyeCaja, elemento.incluyeManual)
        val detalle = "${dueno.id}$SEPARADOR_PRECIOS${dueno.nombre}"
        deseoRepository.findDeQuienDesea(elemento.producto.id!!)
            .filter { it.usuario.id != dueno.id && it.loCumple(elemento.region, completitud, null) }
            .forEach { avisar(it.usuario, TipoAviso.DESEO_EN_BIBLIOTECA, elemento.producto.titulo, detalle) }
    }

    // Avisa a quien tiene el anuncio en favoritos de que su precio ha cambiado (menos al propio vendedor). En el
    // detalle van el precio de antes y el de ahora, separados por ";" ("50.00;45.00"): la app escribe el texto en el
    // idioma de cada uno. Se llama al editar el anuncio, en su misma transacción
    fun avisarCambioPrecio(anuncio: Anuncio, precioAnterior: BigDecimal) {
        val detalle = "${precioAnterior.toPlainString()}$SEPARADOR_PRECIOS${anuncio.precio.toPlainString()}"
        favoritoRepository.findDeQuienGuardo(anuncio.id!!)
            .filter { it.usuario.id != anuncio.vendedor.id }
            .forEach { avisar(it.usuario, TipoAviso.PRECIO_FAVORITO, anuncio.producto.titulo, detalle, anuncio) }
    }

    private fun Aviso.aRespuesta() = AvisoResponse(id!!, tipo, titulo, detalle, anuncio?.id, leido, fecha)
}
