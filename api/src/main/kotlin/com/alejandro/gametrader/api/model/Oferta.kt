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

// Oferta de compra de un usuario. Va o a un anuncio o a un objeto de una biblioteca (nunca a los dos):
// el dueño de lo ofertado la acepta o la rechaza
@Entity
@Table(name = "oferta")
class Oferta(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anuncio_id")
    var anuncio: Anuncio? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "elemento_biblioteca_id")
    var elementoBiblioteca: ElementoBiblioteca? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comprador_id", nullable = false)
    var comprador: Usuario,

    @Column(nullable = false, precision = 8, scale = 2)
    var importe: BigDecimal,

    // Precio que propone el vendedor en su contraoferta, o null si no ha contraofertado
    @Column(precision = 8, scale = 2)
    var contraoferta: BigDecimal? = null,

    // Motivo (opcional) de quien canceló la reserva
    @Column(name = "motivo_cancelacion", length = 300)
    var motivoCancelacion: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var estado: EstadoOferta = EstadoOferta.PENDIENTE,

    @Column(nullable = false, updatable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)

// Dueño de lo que se oferta: el vendedor del anuncio o el dueño del objeto de la biblioteca
val Oferta.vendedor: Usuario get() = anuncio?.vendedor ?: elementoBiblioteca!!.usuario

// Título de lo que se oferta, para el Buzón
val Oferta.titulo: String get() = anuncio?.producto?.titulo ?: elementoBiblioteca!!.producto.titulo

// Quién tiene que responder ahora: el vendedor a una oferta pendiente, y el comprador a una contraoferta
val Oferta.quienResponde: Usuario? get() = when (estado) {
    EstadoOferta.PENDIENTE -> vendedor
    EstadoOferta.CONTRAOFERTA -> comprador
    else -> null
}

// Precio del último paso: el de la contraoferta si la hay, y si no, el ofrecido
val Oferta.importeActual: BigDecimal get() = contraoferta ?: importe
