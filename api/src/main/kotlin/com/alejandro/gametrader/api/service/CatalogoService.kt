package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.PlataformaResponse
import com.alejandro.gametrader.api.dto.ProductoResponse
import com.alejandro.gametrader.api.dto.toResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.Modelo
import com.alejandro.gametrader.api.model.Producto
import com.alejandro.gametrader.api.model.TipoProducto
import com.alejandro.gametrader.api.repository.ModeloRepository
import com.alejandro.gametrader.api.repository.PlataformaRepository
import com.alejandro.gametrader.api.repository.ProductoRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

// Plataformas y productos: los datos de referencia que usa la app en filtros y formularios
@Service
class CatalogoService(
    private val plataformaRepository: PlataformaRepository,
    private val productoRepository: ProductoRepository,
    private val modeloRepository: ModeloRepository,
) {

    // Por orden alfabético, con "Otra" siempre la última
    @Transactional(readOnly = true)
    fun plataformas(): List<PlataformaResponse> =
        plataformaRepository.findAllByOrderByNombreAsc()
            .sortedBy { it.nombre == PLATAFORMA_OTRA }
            .map { it.toResponse() }

    // Comprueba el modelo de un anuncio: es opcional, solo vale para consolas y tiene que ser de esa plataforma
    fun modeloDe(modeloId: Long?, tipo: TipoProducto, plataformaId: Long): Modelo? {
        if (modeloId == null) return null
        if (tipo != TipoProducto.CONSOLA) {
            throw ApiException.peticionIncorrecta("El modelo solo se indica en las consolas")
        }
        val modelo = modeloRepository.findById(modeloId)
            .orElseThrow { ApiException.peticionIncorrecta("El modelo no existe") }
        if (modelo.plataforma.id != plataformaId) {
            throw ApiException.peticionIncorrecta("El modelo no es de esa plataforma")
        }
        return modelo
    }

    // Si ya existe un producto con ese título en esa plataforma se reutiliza; si no, se crea.
    // Lo usan los anuncios y los objetos de las bibliotecas
    fun obtenerOCrearProducto(titulo: String, tipo: TipoProducto, plataformaId: Long): Producto {
        val plataforma = plataformaRepository.findById(plataformaId)
            .orElseThrow { ApiException.peticionIncorrecta("La plataforma no existe") }
        val tituloLimpio = titulo.trim()
        return productoRepository.findFirstByTituloIgnoreCaseAndPlataformaId(tituloLimpio, plataforma.id!!)
            ?: productoRepository.save(Producto(titulo = tituloLimpio, tipo = tipo, plataforma = plataforma))
    }

    @Transactional(readOnly = true)
    fun productos(plataformaId: Long?, texto: String?): List<ProductoResponse> =
        productoRepository.buscar(plataformaId, texto.limpio()).map { it.toResponse() }
}

// Nombre de la plataforma para lo que no está en la lista (database/plataformas.sql)
const val PLATAFORMA_OTRA = "Otra"

// Un texto vacío o con solo espacios se trata como "sin filtro"
internal fun String?.limpio(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
