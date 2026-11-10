package com.alejandro.gametrader.api.model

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
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.LocalDateTime

// Oferta de compra de un usuario sobre un anuncio. El vendedor la acepta o la rechaza
@Entity
@Table(name = "oferta")
class Oferta(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "anuncio_id", nullable = false)
    var anuncio: Anuncio,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comprador_id", nullable = false)
    var comprador: Usuario,

    @Column(nullable = false, precision = 8, scale = 2)
    var importe: BigDecimal,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var estado: EstadoOferta = EstadoOferta.PENDIENTE,

    @Column(nullable = false, updatable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
