package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.aResumen
import com.alejandro.gametrader.api.dto.ComentarioRequest
import com.alejandro.gametrader.api.dto.ComentarioResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.ComentarioResena
import com.alejandro.gametrader.api.repository.ComentarioResenaRepository
import com.alejandro.gametrader.api.repository.ResenaRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

// Comentarios de las reseñas: verlos es público y comentar necesita sesión. Un comentario lo puede
// borrar quien lo escribió o el autor de la reseña, que así modera lo que se dice en la suya
@Service
class ComentarioService(
    private val comentarioRepository: ComentarioResenaRepository,
    private val resenaRepository: ResenaRepository,
    private val usuarioRepository: UsuarioRepository,
) {

    @Transactional(readOnly = true)
    fun comentariosDe(resenaId: Long): List<ComentarioResponse> {
        if (!resenaRepository.existsById(resenaId)) throw ApiException.noEncontrado("La reseña no existe")
        return comentarioRepository.findDeResena(resenaId).map { it.aRespuesta() }
    }

    @Transactional
    fun comentar(usuarioId: Long, resenaId: Long, peticion: ComentarioRequest): ComentarioResponse {
        val resena = resenaRepository.findById(resenaId).orElseThrow { ApiException.noEncontrado("La reseña no existe") }
        val usuario = usuarioRepository.findById(usuarioId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
        val comentario = ComentarioResena(
            resena = resena,
            usuario = usuario,
            texto = peticion.texto!!.trim(),
            fecha = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS),
        )
        return comentarioRepository.save(comentario).aRespuesta()
    }

    @Transactional
    fun borrar(usuarioId: Long, id: Long) {
        val comentario = comentarioRepository.findById(id).orElseThrow { ApiException.noEncontrado("El comentario no existe") }
        if (comentario.usuario.id != usuarioId && comentario.resena.usuario.id != usuarioId) {
            throw ApiException.prohibido("Solo puede borrarlo quien lo escribió o el autor de la reseña")
        }
        comentarioRepository.delete(comentario)
    }

    private fun ComentarioResena.aRespuesta() = ComentarioResponse(
        id = id!!,
        autor = usuario.aResumen(),
        texto = texto,
        fecha = fecha,
    )
}
