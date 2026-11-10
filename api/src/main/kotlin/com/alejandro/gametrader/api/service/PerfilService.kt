package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.JuegoRequest
import com.alejandro.gametrader.api.dto.JuegoResponse
import com.alejandro.gametrader.api.dto.ResenaRequest
import com.alejandro.gametrader.api.dto.ResenaResponse
import com.alejandro.gametrader.api.dto.UsuarioResponse
import com.alejandro.gametrader.api.dto.aJuego
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.JuegoFavorito
import com.alejandro.gametrader.api.model.Resena
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.JuegoFavoritoRepository
import com.alejandro.gametrader.api.repository.ResenaRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile
import java.time.LocalDateTime

const val MAXIMO_FAVORITOS = 4

// Personalización del perfil: foto, juegos favoritos y diario de reseñas. Lo de cada usuario solo lo
// cambia él; cualquiera puede verlo en su perfil público
@Service
class PerfilService(
    private val usuarioRepository: UsuarioRepository,
    private val favoritoRepository: JuegoFavoritoRepository,
    private val resenaRepository: ResenaRepository,
    private val catalogo: CatalogoService,
    private val almacen: AlmacenFotos,
) {

    // La foto nueva sustituye a la anterior, que se borra del disco al confirmar la transacción
    @Transactional
    fun subirFoto(usuarioId: Long, archivo: MultipartFile): UsuarioResponse {
        val usuario = buscar(usuarioId)
        val anterior = usuario.foto
        usuario.foto = almacen.guardar(archivo)
        almacen.borrarAlConfirmar(listOfNotNull(anterior))
        return usuario.toResponse()
    }

    @Transactional(readOnly = true)
    fun abrirFoto(usuarioId: Long): FotoDescarga {
        val foto = buscar(usuarioId).foto ?: throw ApiException.noEncontrado("Este usuario no tiene foto")
        return almacen.abrir(foto)
    }

    @Transactional(readOnly = true)
    fun favoritosDe(usuarioId: Long): List<JuegoResponse> {
        buscar(usuarioId)
        return favoritoRepository.findDelUsuario(usuarioId).map { it.producto.aJuego() }
    }

    // Sustituye la lista entera de favoritos, en el orden recibido. Sin repetidos y como mucho 4
    @Transactional
    fun guardarFavoritos(usuarioId: Long, juegos: List<JuegoRequest>): List<JuegoResponse> {
        if (juegos.size > MAXIMO_FAVORITOS) {
            throw ApiException.peticionIncorrecta("Puedes destacar como mucho $MAXIMO_FAVORITOS juegos favoritos")
        }
        val usuario = buscar(usuarioId)
        val productos = juegos.map { catalogo.obtenerOCrearProducto(it.titulo!!, it.tipo!!, it.plataformaId!!) }
        if (productos.distinctBy { it.id }.size != productos.size) {
            throw ApiException.peticionIncorrecta("Hay juegos repetidos en tus favoritos")
        }
        favoritoRepository.deleteByUsuarioId(usuarioId)
        favoritoRepository.flush()
        productos.forEachIndexed { indice, producto ->
            favoritoRepository.save(JuegoFavorito(usuario = usuario, producto = producto, posicion = indice + 1))
        }
        return productos.map { it.aJuego() }
    }

    @Transactional(readOnly = true)
    fun resenasDe(usuarioId: Long): List<ResenaResponse> {
        buscar(usuarioId)
        return resenaRepository.findDelUsuario(usuarioId).map { it.toResponse() }
    }

    // Una reseña por usuario y juego: si ya había reseñado ese juego, se cambia la reseña
    @Transactional
    fun resenar(usuarioId: Long, peticion: ResenaRequest): ResenaResponse {
        val usuario = buscar(usuarioId)
        val producto = catalogo.obtenerOCrearProducto(peticion.titulo!!, peticion.tipo!!, peticion.plataformaId!!)
        val texto = peticion.texto?.trim()?.ifBlank { null }
        val existente = resenaRepository.findByUsuarioIdAndProductoId(usuarioId, producto.id!!)
        val resena = if (existente != null) {
            existente.puntuacion = peticion.puntuacion!!
            existente.texto = texto
            existente.fecha = LocalDateTime.now()
            existente
        } else {
            resenaRepository.save(Resena(usuario = usuario, producto = producto, puntuacion = peticion.puntuacion!!, texto = texto))
        }
        return resena.toResponse()
    }

    @Transactional
    fun borrarResena(usuarioId: Long, id: Long) {
        val resena = resenaRepository.findById(id).orElseThrow { ApiException.noEncontrado("La reseña no existe") }
        if (resena.usuario.id != usuarioId) {
            throw ApiException.prohibido("Esta reseña no es tuya")
        }
        resenaRepository.delete(resena)
    }

    private fun buscar(id: Long): Usuario =
        usuarioRepository.findById(id).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
}
