package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.ElementoBibliotecaRequest
import com.alejandro.gametrader.api.dto.ElementoBibliotecaResponse
import com.alejandro.gametrader.api.dto.PerfilPublicoResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.ElementoBiblioteca
import com.alejandro.gametrader.api.model.Usuario
import com.alejandro.gametrader.api.repository.DeseoRepository
import com.alejandro.gametrader.api.repository.ElementoBibliotecaRepository
import com.alejandro.gametrader.api.repository.ResenaRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import com.alejandro.gametrader.api.repository.ValoracionBibliotecaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile

// Juegos favoritos que se pueden destacar en una biblioteca
const val MAXIMO_FAVORITOS = 4

// Biblioteca personal: lo que cada usuario tiene en su colección. Solo el dueño añade, edita o quita
// objetos; cualquiera puede ver la biblioteca de otro y su perfil público
@Service
class BibliotecaService(
    private val elementoRepository: ElementoBibliotecaRepository,
    private val usuarioRepository: UsuarioRepository,
    private val valoracionRepository: ValoracionBibliotecaRepository,
    private val catalogo: CatalogoService,
    private val almacen: AlmacenFotos,
    private val resenaRepository: ResenaRepository,
    private val deseoRepository: DeseoRepository,
) {

    @Transactional(readOnly = true)
    fun bibliotecaDe(usuarioId: Long): List<ElementoBibliotecaResponse> {
        buscarUsuario(usuarioId)
        return elementoRepository.findDelUsuario(usuarioId).map { it.toResponse() }
    }

    @Transactional
    fun anadir(usuarioId: Long, peticion: ElementoBibliotecaRequest): ElementoBibliotecaResponse {
        val elemento = ElementoBiblioteca(
            usuario = buscarUsuario(usuarioId),
            producto = catalogo.obtenerOCrearProducto(peticion.titulo!!, peticion.tipo!!, peticion.plataformaId!!),
            conservacion = peticion.conservacion!!,
            incluyeCaja = peticion.incluyeCaja,
            incluyeManual = peticion.incluyeManual,
            comentario = peticion.comentario?.trim()?.ifBlank { null },
        )
        return elementoRepository.save(elemento).toResponse()
    }

    @Transactional
    fun editar(usuarioId: Long, id: Long, peticion: ElementoBibliotecaRequest): ElementoBibliotecaResponse {
        val elemento = elementoPropio(usuarioId, id)
        elemento.producto = catalogo.obtenerOCrearProducto(peticion.titulo!!, peticion.tipo!!, peticion.plataformaId!!)
        elemento.conservacion = peticion.conservacion!!
        elemento.incluyeCaja = peticion.incluyeCaja
        elemento.incluyeManual = peticion.incluyeManual
        elemento.comentario = peticion.comentario?.trim()?.ifBlank { null }
        return elemento.toResponse()
    }

    // Al quitar un objeto se borran también su foto y las ofertas sobre él (ON DELETE CASCADE)
    @Transactional
    fun quitar(usuarioId: Long, id: Long) {
        val elemento = elementoPropio(usuarioId, id)
        elementoRepository.delete(elemento)
        almacen.borrarAlConfirmar(listOfNotNull(elemento.foto))
    }

    // Marca o desmarca un objeto como juego favorito. Como mucho hay 4 favoritos, que salen los primeros
    @Transactional
    fun destacar(usuarioId: Long, id: Long, destacado: Boolean): ElementoBibliotecaResponse {
        val elemento = elementoPropio(usuarioId, id)
        if (destacado && !elemento.destacado && elementoRepository.countByUsuarioIdAndDestacadoTrue(usuarioId) >= MAXIMO_FAVORITOS) {
            throw ApiException.conflicto("Puedes tener como mucho $MAXIMO_FAVORITOS juegos favoritos")
        }
        elemento.destacado = destacado
        return elemento.toResponse()
    }

    // Cada objeto tiene como mucho una foto: si ya tenía, la nueva la sustituye
    @Transactional
    fun subirFoto(usuarioId: Long, id: Long, archivo: MultipartFile): ElementoBibliotecaResponse {
        val elemento = elementoPropio(usuarioId, id)
        val anterior = elemento.foto
        elemento.foto = almacen.guardar(archivo)
        almacen.borrarAlConfirmar(listOfNotNull(anterior))
        return elemento.toResponse()
    }

    @Transactional(readOnly = true)
    fun abrirFoto(id: Long): FotoDescarga {
        val elemento = elementoRepository.findById(id)
            .orElseThrow { ApiException.noEncontrado("El objeto de la biblioteca no existe") }
        val foto = elemento.foto ?: throw ApiException.noEncontrado("Este objeto no tiene foto")
        return almacen.abrir(foto)
    }

    @Transactional(readOnly = true)
    fun perfilPublico(usuarioId: Long): PerfilPublicoResponse = buscarUsuario(usuarioId).aPerfilPublico()

    // Descubrir bibliotecas: usuarios con objetos que coinciden con la búsqueda, de mejor a peor valorados
    // (los que aún no tienen valoraciones, al final)
    @Transactional(readOnly = true)
    fun descubrir(texto: String?, plataformaId: Long?): List<PerfilPublicoResponse> =
        elementoRepository.buscarPropietarios(texto.limpio(), plataformaId)
            .map { it.aPerfilPublico() }
            .sortedWith(
                compareByDescending<PerfilPublicoResponse> { it.valoracionMedia ?: -1.0 }
                    .thenByDescending { it.objetosBiblioteca },
            )

    private fun Usuario.aPerfilPublico() = PerfilPublicoResponse(
        id = id!!,
        nombre = nombre,
        ciudad = ciudad,
        objetosBiblioteca = elementoRepository.countByUsuarioId(id!!),
        valoracionMedia = valoracionRepository.mediaDe(id!!),
        numeroValoraciones = valoracionRepository.countByPropietarioId(id!!),
        aceptaOfertasBiblioteca = aceptaOfertasBiblioteca,
        numeroResenas = resenaRepository.countByUsuarioId(id!!),
        numeroDeseos = deseoRepository.countByUsuarioId(id!!),
    )

    private fun buscarUsuario(id: Long): Usuario =
        usuarioRepository.findById(id).orElseThrow { ApiException.noEncontrado("El usuario no existe") }

    private fun elementoPropio(usuarioId: Long, id: Long): ElementoBiblioteca {
        val elemento = elementoRepository.findById(id)
            .orElseThrow { ApiException.noEncontrado("El objeto de la biblioteca no existe") }
        if (elemento.usuario.id != usuarioId) {
            throw ApiException.prohibido("Este objeto no es de tu biblioteca")
        }
        return elemento
    }
}
