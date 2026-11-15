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
import java.time.LocalDateTime

// Un aviso para un usuario: que le han cancelado una reserva o que ha salido a la venta algo de su lista de
// deseos. La app forma el texto según el tipo, con el título (el juego) y el detalle (el motivo o el precio)
@Entity
@Table(name = "aviso")
class Aviso(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    var usuario: Usuario,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var tipo: TipoAviso,

    @Column(nullable = false, length = 150)
    var titulo: String,

    @Column(length = 300)
    var detalle: String? = null,

    // El anuncio del que habla, para abrirlo al tocar el aviso. Null si se ha borrado
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "anuncio_id")
    var anuncio: Anuncio? = null,

    @Column(nullable = false)
    var leido: Boolean = false,

    @Column(nullable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
