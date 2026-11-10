package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.PerfilRequest
import com.alejandro.gametrader.api.dto.UsuarioResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Perfil del usuario conectado: consultarlo y editar nombre y ciudad
@Service
class UsuarioService(private val usuarioRepository: UsuarioRepository) {

    @Transactional(readOnly = true)
    fun obtener(usuarioId: Long): UsuarioResponse = buscar(usuarioId).toResponse()

    @Transactional
    fun actualizarPerfil(usuarioId: Long, peticion: PerfilRequest): UsuarioResponse {
        val usuario = buscar(usuarioId)
        usuario.nombre = peticion.nombre!!.trim()
        usuario.ciudad = peticion.ciudad?.trim()?.ifBlank { null }
        peticion.aceptaOfertasBiblioteca?.let { usuario.aceptaOfertasBiblioteca = it }
        peticion.biografia?.let { usuario.biografia = it.trim().ifBlank { null } }
        return usuario.toResponse()
    }

    private fun buscar(usuarioId: Long): Usuario =
        usuarioRepository.findById(usuarioId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
}
