package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.ValoracionRequest
import com.alejandro.gametrader.api.dto.ValoracionResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.ValoracionBiblioteca
import com.alejandro.gametrader.api.repository.UsuarioRepository
import com.alejandro.gametrader.api.repository.ValoracionBibliotecaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

// Valoraciones de las bibliotecas: cada usuario valora una biblioteca una sola vez (si vuelve a valorar,
// se cambia su valoración) y nunca la suya
@Service
class ValoracionService(
    private val valoracionRepository: ValoracionBibliotecaRepository,
    private val usuarioRepository: UsuarioRepository,
) {

    @Transactional(readOnly = true)
    fun valoracionesDe(propietarioId: Long): List<ValoracionResponse> =
        valoracionRepository.findDelPropietario(propietarioId).map { it.toResponse() }

    @Transactional
    fun valorar(autorId: Long, propietarioId: Long, peticion: ValoracionRequest): ValoracionResponse {
        if (autorId == propietarioId) {
            throw ApiException.conflicto("No puedes valorar tu propia biblioteca")
        }
        val propietario = usuarioRepository.findById(propietarioId)
            .orElseThrow { ApiException.noEncontrado("El usuario no existe") }
        val comentario = peticion.comentario?.trim()?.ifBlank { null }

        val existente = valoracionRepository.findByPropietarioIdAndAutorId(propietarioId, autorId)
        val valoracion = if (existente != null) {
            existente.puntuacion = peticion.puntuacion!!
            existente.comentario = comentario
            existente.fecha = LocalDateTime.now()
            existente
        } else {
            val autor = usuarioRepository.findById(autorId)
                .orElseThrow { ApiException.noEncontrado("El usuario no existe") }
            valoracionRepository.save(
                ValoracionBiblioteca(
                    propietario = propietario,
                    autor = autor,
                    puntuacion = peticion.puntuacion!!,
                    comentario = comentario,
                ),
            )
        }
        return valoracion.toResponse()
    }
}
