package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.aResumen
import com.alejandro.gametrader.api.dto.MeGustaResponse
import com.alejandro.gametrader.api.dto.ResenaRequest
import com.alejandro.gametrader.api.dto.ResenaResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.MeGustaResena
import com.alejandro.gametrader.api.model.Resena
import com.alejandro.gametrader.api.repository.AmistadRepository
import com.alejandro.gametrader.api.repository.ComentarioResenaRepository
import com.alejandro.gametrader.api.repository.MeGustaResenaRepository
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
// crear, cambiar o borrar las mías y darles "me gusta". [lectorId] es quien pide las reseñas, para
// saber a cuáles les ha dado "me gusta" (null si no hay sesión)
@Service
class ResenaService(
    private val resenaRepository: ResenaRepository,
    private val usuarioRepository: UsuarioRepository,
    private val amistadRepository: AmistadRepository,
    private val catalogo: CatalogoService,
    private val meGustaRepository: MeGustaResenaRepository,
    private val comentarioRepository: ComentarioResenaRepository,
) {

    @Transactional(readOnly = true)
    fun resenasDe(usuarioId: Long, lectorId: Long?): List<ResenaResponse> {
        if (!usuarioRepository.existsById(usuarioId)) throw ApiException.noEncontrado("El usuario no existe")
        return aRespuestas(resenaRepository.findDelUsuario(usuarioId), lectorId)
    }

    // Una reseña sola, para enseñarla encima de sus comentarios
    @Transactional(readOnly = true)
    fun resena(id: Long, lectorId: Long?): ResenaResponse {
        val resena = resenaRepository.findById(id).orElseThrow { ApiException.noEncontrado("La reseña no existe") }
        return aRespuestas(listOf(resena), lectorId).single()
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
        return aRespuestas(resenas, usuarioId)
    }

    // Una reseña por usuario y juego: si ya había reseñado ese juego, se cambia su reseña
    @Transactional
    fun resenar(usuarioId: Long, peticion: ResenaRequest): ResenaResponse {
        val usuario = usuarioRepository.findById(usuarioId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
        val juego = catalogo.juegoDe(peticion.juegoId)
        val producto = catalogo.productoDe(peticion.titulo!!, peticion.tipo!!, peticion.plataformaId!!, juego)
        val texto = peticion.texto?.trim()?.ifBlank { null }
        val ahora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS)
        val resena = resenaRepository.findByUsuarioIdAndProductoId(usuarioId, producto.id!!)?.apply {
            puntuacion = peticion.puntuacion!!
            this.texto = texto
            fecha = ahora
            this.juego = juego
        } ?: resenaRepository.save(Resena(usuario, producto, peticion.puntuacion!!, texto, ahora, juego))
        return aRespuestas(listOf(resena), usuarioId).single()
    }

    // Solo su autor puede borrar una reseña. Sus "me gusta" y comentarios los borra la base de datos (CASCADE)
    @Transactional
    fun borrar(usuarioId: Long, id: Long) {
        val resena = resenaRepository.findById(id).orElseThrow { ApiException.noEncontrado("La reseña no existe") }
        if (resena.usuario.id != usuarioId) throw ApiException.prohibido("Esta reseña no es tuya")
        resenaRepository.delete(resena)
    }

    // Dar "me gusta" dos veces no hace nada: el resultado es el mismo
    @Transactional
    fun darMeGusta(usuarioId: Long, resenaId: Long): MeGustaResponse {
        val resena = resenaRepository.findById(resenaId).orElseThrow { ApiException.noEncontrado("La reseña no existe") }
        if (meGustaRepository.findByUsuarioIdAndResenaId(usuarioId, resenaId) == null) {
            val usuario = usuarioRepository.findById(usuarioId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
            meGustaRepository.save(MeGustaResena(usuario, resena))
        }
        return MeGustaResponse(meGustaRepository.countByResenaId(resenaId), meGustaAMi = true)
    }

    @Transactional
    fun quitarMeGusta(usuarioId: Long, resenaId: Long): MeGustaResponse {
        if (!resenaRepository.existsById(resenaId)) throw ApiException.noEncontrado("La reseña no existe")
        meGustaRepository.findByUsuarioIdAndResenaId(usuarioId, resenaId)?.let(meGustaRepository::delete)
        return MeGustaResponse(meGustaRepository.countByResenaId(resenaId), meGustaAMi = false)
    }

    // Los "me gusta" y los comentarios de todas las reseñas se cuentan con tres consultas en total,
    // tenga la lista 1 reseña o 50
    private fun aRespuestas(resenas: List<Resena>, lectorId: Long?): List<ResenaResponse> {
        if (resenas.isEmpty()) return emptyList()
        val ids = resenas.map { it.id!! }
        val meGustas = meGustaRepository.contarPorResena(ids).associate { it.resenaId to it.cantidad }
        val comentarios = comentarioRepository.contarPorResena(ids).associate { it.resenaId to it.cantidad }
        val mias = lectorId?.let { meGustaRepository.resenasConMeGusta(it, ids).toSet() }.orEmpty()
        return resenas.map { resena ->
            ResenaResponse(
                id = resena.id!!,
                autor = resena.usuario.aResumen(),
                titulo = resena.producto.titulo,
                tipo = resena.producto.tipo,
                plataformaId = resena.producto.plataforma.id!!,
                plataforma = resena.producto.plataforma.nombre,
                puntuacion = resena.puntuacion,
                texto = resena.texto,
                fecha = resena.fecha,
                meGustas = meGustas[resena.id] ?: 0,
                meGustaAMi = resena.id in mias,
                numeroComentarios = comentarios[resena.id] ?: 0,
                juego = resena.juego?.toResponse(),
            )
        }
    }
}
