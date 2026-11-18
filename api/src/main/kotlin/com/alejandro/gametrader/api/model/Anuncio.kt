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
import java.math.BigDecimal
import java.time.LocalDateTime

// Un usuario vende un producto concreto, con su precio y su estado
@Entity
@Table(name = "anuncio")
class Anuncio(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vendedor_id", nullable = false)
    var vendedor: Usuario,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    var producto: Producto,

    // Solo en las consolas, y es opcional
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "modelo_id")
    var modelo: Modelo? = null,

    // Juego del catálogo, si se eligió al publicar
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "juego_id")
    var juego: JuegoCatalogo? = null,

    // Región de la copia: la del juego del catálogo, o la que indique el vendedor (opcional)
    @Enumerated(EnumType.STRING)
    var region: RegionJuego? = null,

    @Column(columnDefinition = "TEXT")
    var descripcion: String? = null,

    @Column(nullable = false, precision = 8, scale = 2)
    var precio: BigDecimal,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var conservacion: EstadoConservacion,

    @Column(name = "incluye_caja", nullable = false)
    var incluyeCaja: Boolean = false,

    @Column(name = "incluye_manual", nullable = false)
    var incluyeManual: Boolean = false,

    // Folletos, pósteres, tarjetas...
    @Column(name = "incluye_insertos", nullable = false)
    var incluyeInsertos: Boolean = false,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var estado: EstadoAnuncio = EstadoAnuncio.DISPONIBLE,

    @Column(name = "fecha_publicacion", nullable = false, updatable = false)
    var fechaPublicacion: LocalDateTime = LocalDateTime.now(),

    @Column(name = "fecha_venta")
    var fechaVenta: LocalDateTime? = null,

    // Si se borra el anuncio, se borran sus fotos. Las ofertas las borra MySQL (ON DELETE CASCADE)
    @OneToMany(mappedBy = "anuncio", cascade = [CascadeType.ALL], orphanRemoval = true)
    @OrderBy("posicion ASC")
    var fotos: MutableList<Foto> = mutableListOf(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
