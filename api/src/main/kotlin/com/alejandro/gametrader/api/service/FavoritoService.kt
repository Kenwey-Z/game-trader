package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.FavoritoResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Favorito
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.FavoritoRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Favoritos de cada usuario, guardados en el servidor para verlos igual en el móvil y en el ordenador. Guardar y
// quitar se pueden repetir sin error: guardar uno que ya está, o quitar uno que no está, no cambia nada
@Service
class FavoritoService(
    private val favoritoRepository: FavoritoRepository,
    private val anuncioRepository: AnuncioRepository,
    private val usuarioRepository: UsuarioRepository,
) {

    @Transactional(readOnly = true)
    fun misFavoritos(usuarioId: Long): List<FavoritoResponse> =
        favoritoRepository.findDelUsuario(usuarioId).map { FavoritoResponse(it.anuncio.toResponse(), it.precioGuardado, it.fecha) }

    // Se guarda con el precio que tiene ahora el anuncio
    @Transactional
    fun guardar(usuarioId: Long, anuncioId: Long) {
        if (favoritoRepository.findByUsuarioIdAndAnuncioId(usuarioId, anuncioId) != null) return
        val anuncio = anuncioRepository.findById(anuncioId).orElseThrow { ApiException.noEncontrado("El anuncio no existe") }
        val usuario = usuarioRepository.getReferenceById(usuarioId)
        favoritoRepository.save(Favorito(usuario = usuario, anuncio = anuncio, precioGuardado = anuncio.precio))
    }

    @Transactional
    fun quitar(usuarioId: Long, anuncioId: Long) {
        favoritoRepository.findByUsuarioIdAndAnuncioId(usuarioId, anuncioId)?.let(favoritoRepository::delete)
    }
}
