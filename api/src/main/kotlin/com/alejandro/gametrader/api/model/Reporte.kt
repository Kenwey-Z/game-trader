package com.alejandro.gametrader.api.model

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import java.time.LocalDateTime

// Reporte de un usuario sobre un anuncio, sobre otro usuario o sobre la app. Lo revisa el administrador desde
// el panel de escritorio, que cambia el estado y puede apuntar una nota interna que el usuario no ve
@Entity
@Table(name = "reporte")
class Reporte(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id", nullable = false)
    var autor: Usuario,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var tipo: TipoReporte,

    // Solo en los reportes de un anuncio. Null también si el anuncio se ha borrado después
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anuncio_id")
    var anuncio: Anuncio? = null,

    // Solo en los reportes de un usuario
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_reportado_id")
    var usuarioReportado: Usuario? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var categoria: CategoriaReporte,

    @Column(nullable = false, length = 100)
    var asunto: String,

    @Column(length = 1000)
    var descripcion: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var estado: EstadoReporte = EstadoReporte.ABIERTO,

    @Column(name = "nota_interna", length = 1000)
    var notaInterna: String? = null,

    // Respuesta del soporte para quien lo reportó (la nota interna no la ve)
    @Column(length = 1000)
    var respuesta: String? = null,

    @Column(nullable = false, updatable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    @OneToMany(mappedBy = "reporte", cascade = [CascadeType.ALL], orphanRemoval = true)
    @OrderBy("id ASC")
    var fotos: MutableList<FotoReporte> = mutableListOf(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)

// Foto adjunta a un reporte (como mucho 3). Se guarda en la carpeta de fotos, como las de los anuncios
@Entity
@Table(name = "reporte_foto")
class FotoReporte(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporte_id", nullable = false)
    var reporte: Reporte,

    @Column(nullable = false)
    var archivo: String,

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
