package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.FotoResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Foto
import com.alejandro.gametrader.api.model.Rol
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.FotoRepository
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile

// Fotos de los anuncios: como mucho 5 por anuncio, y solo las gestiona su vendedor (borrar, también un admin)
@Service
class FotoService(
    private val anuncioRepository: AnuncioRepository,
    private val fotoRepository: FotoRepository,
    private val almacen: AlmacenFotos,
    @param:Value("\${app.fotos.maximo-por-anuncio}") private val maximoPorAnuncio: Int,
) {

    // Guarda la foto en disco y la añade al final del anuncio
    @Transactional
    fun subir(usuarioId: Long, anuncioId: Long, archivo: MultipartFile): FotoResponse {
        val anuncio = anuncioRepository.findById(anuncioId)
            .orElseThrow { ApiException.noEncontrado("El anuncio no existe") }
        if (anuncio.vendedor.id != usuarioId) {
            throw ApiException.prohibido("Este anuncio no es tuyo")
        }
        if (anuncio.fotos.size >= maximoPorAnuncio) {
            throw ApiException.conflicto("Un anuncio puede tener como máximo $maximoPorAnuncio fotos")
        }
        val nombreArchivo = almacen.guardar(archivo)
        val posicion = (anuncio.fotos.maxOfOrNull { it.posicion } ?: 0) + 1
        val foto = Foto(anuncio = anuncio, archivo = nombreArchivo, posicion = posicion)
        anuncio.fotos.add(foto)
        return fotoRepository.save(foto).toResponse()
    }

    @Transactional(readOnly = true)
    fun abrir(id: Long): FotoDescarga {
        val foto = fotoRepository.findById(id)
            .orElseThrow { ApiException.noEncontrado("La foto no existe") }
        return almacen.abrir(foto.archivo)
    }

    @Transactional
    fun borrar(usuario: UsuarioAutenticado, id: Long) {
        val foto = fotoRepository.findById(id)
            .orElseThrow { ApiException.noEncontrado("La foto no existe") }
        val anuncio = foto.anuncio
        if (anuncio.vendedor.id != usuario.id && usuario.rol != Rol.ADMIN) {
            throw ApiException.prohibido("Esta foto no es tuya")
        }
        anuncio.fotos.remove(foto)
        fotoRepository.delete(foto)
        almacen.borrarAlConfirmar(listOf(foto.archivo))
    }
}
