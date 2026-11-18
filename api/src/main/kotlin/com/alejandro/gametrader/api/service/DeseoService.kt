package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.DeseoRequest
import com.alejandro.gametrader.api.dto.DeseoResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Deseo
import com.alejandro.gametrader.api.model.EstadoAnuncio
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.DeseoRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Lista de deseos: los juegos que busca un usuario. Cada deseo dice cuántos anuncios de ese juego
// hay a la venta ahora mismo, para que el usuario vea enseguida si lo puede comprar
@Service
class DeseoService(
    private val deseoRepository: DeseoRepository,
    private val usuarioRepository: UsuarioRepository,
    private val anuncioRepository: AnuncioRepository,
    private val catalogo: CatalogoService,
) {

    @Transactional(readOnly = true)
    fun deseosDe(usuarioId: Long): List<DeseoResponse> {
        if (!usuarioRepository.existsById(usuarioId)) throw ApiException.noEncontrado("El usuario no existe")
        return deseoRepository.findDelUsuario(usuarioId).map { it.aRespuesta(usuarioId) }
    }

    @Transactional
    fun anadir(usuarioId: Long, peticion: DeseoRequest): DeseoResponse {
        val usuario = usuarioRepository.findById(usuarioId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
        val juego = catalogo.juegoDe(peticion.juegoId)
        val producto = catalogo.productoDe(peticion.titulo!!, peticion.tipo!!, peticion.plataformaId!!, juego)
        if (deseoRepository.existsByUsuarioIdAndProductoId(usuarioId, producto.id!!)) {
            throw ApiException.conflicto("Ese juego ya está en tu lista de deseos")
        }
        return deseoRepository.save(Deseo(usuario, producto, juego)).aRespuesta(usuarioId)
    }

    // Solo el dueño de la lista puede quitar un deseo
    @Transactional
    fun quitar(usuarioId: Long, id: Long) {
        val deseo = deseoRepository.findById(id).orElseThrow { ApiException.noEncontrado("Ese deseo no existe") }
        if (deseo.usuario.id != usuarioId) throw ApiException.prohibido("Ese deseo no es de tu lista")
        deseoRepository.delete(deseo)
    }

    private fun Deseo.aRespuesta(usuarioId: Long) = DeseoResponse(
        id = id!!,
        titulo = producto.titulo,
        tipo = producto.tipo,
        plataformaId = producto.plataforma.id!!,
        plataforma = producto.plataforma.nombre,
        anunciosDisponibles = anuncioRepository.countByProductoIdAndEstadoAndVendedorIdNot(
            producto.id!!,
            EstadoAnuncio.DISPONIBLE,
            usuarioId,
        ),
        fecha = fecha,
        juego = juego?.toResponse(),
    )
}
