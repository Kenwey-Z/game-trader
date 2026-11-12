package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.ResenaRequest
import com.alejandro.gametrader.api.dto.ResenaResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Resena
import com.alejandro.gametrader.api.repository.AmistadRepository
import com.alejandro.gametrader.api.repository.ResenaRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

// Reseñas que caben en el feed de una vez
const val RESENAS_POR_FEED = 50

// Reseñas de juegos: las de un usuario, el feed con las últimas de todos (o solo de mis amigos),
// y crear, cambiar o borrar las mías
@Service
class ResenaService(
    private val resenaRepository: ResenaRepository,
    private val usuarioRepository: UsuarioRepository,
    private val amistadRepository: AmistadRepository,
    private val catalogo: CatalogoService,
) {

    @Transactional(readOnly = true)
    fun resenasDe(usuarioId: Long): List<ResenaResponse> {
        if (!usuarioRepository.existsById(usuarioId)) throw ApiException.noEncontrado("El usuario no existe")
        return resenaRepository.findDelUsuario(usuarioId).map { it.aRespuesta() }
    }

    // Las últimas reseñas. Con soloAmigos, solo las de mis amigos (si no tengo amigos, la lista sale vacía)
    @Transactional(readOnly = true)
    fun feed(usuarioId: Long, soloAmigos: Boolean): List<ResenaResponse> {
        val pagina = PageRequest.of(0, RESENAS_POR_FEED)
        val resenas = if (soloAmigos) {
            val amigos = amistadRepository.aceptadasDe(usuarioId).map { it.otroUsuario(usuarioId).id!! }
            if (amigos.isEmpty()) emptyList() else resenaRepository.recientesDe(amigos, pagina)
        } else {
            resenaRepository.recientes(pagina)
        }
        return resenas.map { it.aRespuesta() }
    }

    // Una reseña por usuario y juego: si ya había reseñado ese juego, se cambia su reseña
    @Transactional
    fun resenar(usuarioId: Long, peticion: ResenaRequest): ResenaResponse {
        val usuario = usuarioRepository.findById(usuarioId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
        val producto = catalogo.obtenerOCrearProducto(peticion.titulo!!, peticion.tipo!!, peticion.plataformaId!!)
        val texto = peticion.texto?.trim()?.ifBlank { null }
        val ahora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
        val resena = resenaRepository.findByUsuarioIdAndProductoId(usuarioId, producto.id!!)?.apply {
            puntuacion = peticion.puntuacion!!
            this.texto = texto
            fecha = ahora
        } ?: resenaRepository.save(Resena(usuario, producto, peticion.puntuacion!!, texto, ahora))
        return resena.aRespuesta()
    }

    // Solo su autor puede borrar una reseña
    @Transactional
    fun borrar(usuarioId: Long, id: Long) {
        val resena = resenaRepository.findById(id).orElseThrow { ApiException.noEncontrado("La reseña no existe") }
        if (resena.usuario.id != usuarioId) throw ApiException.prohibido("Esta reseña no es tuya")
        resenaRepository.delete(resena)
    }

    private fun Resena.aRespuesta() = ResenaResponse(
        id = id!!,
        autor = usuario.aResumen(),
        titulo = producto.titulo,
        tipo = producto.tipo,
        plataformaId = producto.plataforma.id!!,
        plataforma = producto.plataforma.nombre,
        puntuacion = puntuacion,
        texto = texto,
        fecha = fecha,
    )
}
