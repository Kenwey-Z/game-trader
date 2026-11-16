package com.alejandro.gametrader.api.service

import com.alejandro.gametrader.api.dto.ReporteRequest
import com.alejandro.gametrader.api.dto.ReporteResponse
import com.alejandro.gametrader.api.exception.ApiException
import com.alejandro.gametrader.api.model.CategoriaReporte
import com.alejandro.gametrader.api.model.FotoReporte
import com.alejandro.gametrader.api.model.Reporte
import com.alejandro.gametrader.api.model.TipoReporte
import com.alejandro.gametrader.api.repository.AnuncioRepository
import com.alejandro.gametrader.api.repository.ReporteRepository
import com.alejandro.gametrader.api.repository.UsuarioRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.mail.MailException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.multipart.MultipartFile
import java.time.LocalDate

// Como mucho 3 fotos por reporte
const val MAXIMO_FOTOS_REPORTE = 3

// Reportes de los usuarios sobre un anuncio, otro usuario o la app. Al crearlo se envía un resumen al correo de
// soporte; el administrador lo revisa y lo cierra desde el panel de escritorio
@Service
class ReporteService(
    private val reporteRepository: ReporteRepository,
    private val usuarioRepository: UsuarioRepository,
    private val anuncioRepository: AnuncioRepository,
    private val almacen: AlmacenFotos,
    private val correo: CorreoService,
    @param:Value("\${app.reportes.maximo-diario:5}") private val maximoDiario: Int,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun crear(autorId: Long, peticion: ReporteRequest, fotos: List<MultipartFile>): ReporteResponse {
        val autor = usuarioRepository.findById(autorId).orElseThrow { ApiException.noEncontrado("El usuario no existe") }
        val tipo = peticion.tipo!!
        val categoria = peticion.categoria!!
        if (categoria !in tipo.categorias) {
            throw ApiException(HttpStatus.BAD_REQUEST, "Ese motivo no vale para este reporte", mapOf("categoria" to "no_valida"))
        }
        val descripcion = peticion.descripcion?.trim()?.ifBlank { null }
        // "Otro" no dice nada por sí solo: hay que explicarlo
        if (categoria == CategoriaReporte.OTRO && descripcion == null) {
            throw ApiException(HttpStatus.BAD_REQUEST, "Explica el motivo en la descripción", mapOf("descripcion" to "obligatoria"))
        }
        val fotosValidas = fotos.filterNot { it.isEmpty }
        if (fotosValidas.size > MAXIMO_FOTOS_REPORTE) {
            throw ApiException.peticionIncorrecta("Un reporte puede llevar como mucho $MAXIMO_FOTOS_REPORTE fotos")
        }
        // Límite diario: frena a quien quiera llenar el buzón de soporte
        val hoy = LocalDate.now().atStartOfDay()
        if (reporteRepository.countByAutorIdAndFechaAfter(autorId, hoy) >= maximoDiario) {
            throw ApiException(HttpStatus.TOO_MANY_REQUESTS, "Ya has enviado $maximoDiario reportes hoy. Inténtalo mañana")
        }

        val reporte = Reporte(autor = autor, tipo = tipo, categoria = categoria, asunto = peticion.asunto!!.trim(), descripcion = descripcion)
        when (tipo) {
            TipoReporte.ANUNCIO -> {
                val anuncio = anuncioRepository.findById(peticion.anuncioId ?: throw ApiException.peticionIncorrecta("Falta el anuncio"))
                    .orElseThrow { ApiException.noEncontrado("El anuncio no existe") }
                if (anuncio.vendedor.id == autorId) throw ApiException.peticionIncorrecta("No puedes reportar tu propio anuncio")
                reporte.anuncio = anuncio
            }
            TipoReporte.USUARIO -> {
                val reportado = usuarioRepository.findById(peticion.usuarioId ?: throw ApiException.peticionIncorrecta("Falta el usuario"))
                    .orElseThrow { ApiException.noEncontrado("El usuario no existe") }
                if (reportado.id == autorId) throw ApiException.peticionIncorrecta("No puedes reportarte a ti mismo")
                reporte.usuarioReportado = reportado
            }
            TipoReporte.APP -> Unit
        }
        // Las fotos se comprueban y se guardan como las de los anuncios; si algo falla, se borran solas
        fotosValidas.forEach { reporte.fotos.add(FotoReporte(reporte = reporte, archivo = almacen.guardar(it))) }
        val guardado = reporteRepository.save(reporte)
        avisarSoporte(guardado)
        return guardado.aRespuesta()
    }

    @Transactional(readOnly = true)
    fun misReportes(autorId: Long): List<ReporteResponse> =
        reporteRepository.findByAutorIdOrderByFechaDescIdDesc(autorId).map { it.aRespuesta() }

    // El reporte ya está guardado y el administrador lo verá en el panel: si el correo no sale, solo se apunta
    private fun avisarSoporte(reporte: Reporte) {
        try {
            correo.enviarReporte(
                id = reporte.id!!,
                tipo = reporte.tipo.name,
                categoria = reporte.categoria.name,
                asunto = reporte.asunto,
                descripcion = reporte.descripcion,
                autor = "@${reporte.autor.nombreUsuario} (${reporte.autor.email})",
                sobre = reporte.sobre(),
                numeroFotos = reporte.fotos.size,
            )
        } catch (e: MailException) {
            log.warn("No se pudo enviar al soporte el reporte {}: {}", reporte.id, e.message)
        }
    }

    private fun Reporte.sobre(): String? = when (tipo) {
        TipoReporte.ANUNCIO -> anuncio?.let { "${it.producto.titulo} (anuncio ${it.id})" }
        TipoReporte.USUARIO -> usuarioReportado?.let { "@${it.nombreUsuario}" }
        TipoReporte.APP -> null
    }

    private fun Reporte.aRespuesta() = ReporteResponse(
        id = id!!,
        tipo = tipo,
        categoria = categoria,
        asunto = asunto,
        descripcion = descripcion,
        estado = estado,
        fecha = fecha,
        numeroFotos = fotos.size,
        respuesta = respuesta,
        sobre = when (tipo) {
            TipoReporte.ANUNCIO -> anuncio?.producto?.titulo
            TipoReporte.USUARIO -> usuarioReportado?.let { "@${it.nombreUsuario}" }
            TipoReporte.APP -> null
        },
    )
}
