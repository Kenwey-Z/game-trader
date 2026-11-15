package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.DisponibleResponse
import com.alejandro.gametrader.api.dto.PerfilRequest
import com.alejandro.gametrader.api.dto.UsuarioResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile

// Perfil del usuario conectado: consultarlo, editar nombre, nombre de usuario y ciudad, y su foto de perfil
@Service
class UsuarioService(
    private val usuarioRepository: UsuarioRepository,
    private val almacen: AlmacenFotos,
) {

    @Transactional(readOnly = true)
    fun obtener(usuarioId: Long): UsuarioResponse = buscar(usuarioId).toResponse()

    @Transactional
    fun actualizarPerfil(usuarioId: Long, peticion: PerfilRequest): UsuarioResponse {
        val usuario = buscar(usuarioId)
        usuario.nombre = peticion.nombre!!.trim()
        usuario.ciudad = peticion.ciudad?.trim()?.ifBlank { null }
        peticion.nombreUsuario?.trim()?.lowercase()?.let { nuevo ->
            if (nuevo != usuario.nombreUsuario && usuarioRepository.existsByNombreUsuarioIgnoreCase(nuevo)) {
                throw ApiException(HttpStatus.CONFLICT, "Ese nombre de usuario ya está cogido", mapOf("nombreUsuario" to "ocupado"))
            }
            usuario.nombreUsuario = nuevo
        }
        peticion.aceptaOfertasBiblioteca?.let { usuario.aceptaOfertasBiblioteca = it }
        return usuario.toResponse()
    }

    // Cada usuario tiene como mucho una foto: la nueva sustituye a la anterior, que se borra del disco
    // cuando la transacción termina bien
    @Transactional
    fun subirFoto(usuarioId: Long, archivo: MultipartFile): UsuarioResponse {
        val usuario = buscar(usuarioId)
        val anterior = usuario.foto
        usuario.foto = almacen.guardar(archivo)
        almacen.borrarAlConfirmar(listOfNotNull(anterior))
        return usuario.toResponse()
    }

    @Transactional
    fun quitarFoto(usuarioId: Long): UsuarioResponse {
        val usuario = buscar(usuarioId)
        almacen.borrarAlConfirmar(listOfNotNull(usuario.foto))
        usuario.foto = null
        return usuario.toResponse()
    }

    // Si un nombre de usuario está libre. Sin distinguir mayúsculas, igual que la base de datos
    @Transactional(readOnly = true)
    fun disponible(nombreUsuario: String): DisponibleResponse =
        DisponibleResponse(!usuarioRepository.existsByNombreUsuarioIgnoreCase(nombreUsuario.trim()))

    // La foto de perfil es pública, igual que el nombre: la ve cualquiera que vea al usuario
    @Transactional(readOnly = true)
    fun abrirFoto(usuarioId: Long): FotoDescarga {
        val foto = buscar(usuarioId).foto ?: throw ApiException.noEncontrado("Este usuario no tiene foto")
        return almacen.abrir(foto)
    }

    private fun buscar(usuarioId: Long): Usuario =
        usuarioRepository.findById(usuarioId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
}
