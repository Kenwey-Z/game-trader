package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.AvisoResponse
import com.alejandro.gametrader.api.model.Anuncio
import com.alejandro.gametrader.api.model.Aviso
import com.alejandro.gametrader.api.model.TipoAviso
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.AvisoRepository
import com.alejandro.gametrader.api.repository.DeseoRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Avisos para los usuarios: los crean otros servicios (al cancelar una reserva o al publicar un anuncio) y el
// usuario los ve en "Avisos". Al abrir la lista quedan como leídos
@Service
class AvisoService(
    private val avisoRepository: AvisoRepository,
    private val deseoRepository: DeseoRepository,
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

    // Avisa a quien tiene el producto del anuncio en su lista de deseos (menos al propio vendedor). En el detalle
    // va el precio. Se llama al publicar el anuncio, en su misma transacción
    fun avisarDeseos(anuncio: Anuncio) {
        deseoRepository.findDeQuienDesea(anuncio.producto.id!!)
            .filter { it.usuario.id != anuncio.vendedor.id }
            .forEach { avisar(it.usuario, TipoAviso.DESEO_EN_VENTA, anuncio.producto.titulo, anuncio.precio.toPlainString(), anuncio) }
    }

    private fun Aviso.aRespuesta() = AvisoResponse(id!!, tipo, titulo, detalle, anuncio?.id, leido, fecha)
}
