package com.alejandro.gametrader.api.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.LocalDateTime

// Un anuncio que un usuario ha guardado en sus favoritos. Se guarda en el servidor para verlo igual en el móvil y en
// el ordenador. precioGuardado es el precio cuando se guardó, para enseñar si ha bajado o subido desde entonces
@Entity
@Table(name = "favorito")
class Favorito(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    var usuario: Usuario,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "anuncio_id", nullable = false)
    var anuncio: Anuncio,

    @Column(name = "precio_guardado", nullable = false, precision = 8, scale = 2)
    var precioGuardado: BigDecimal,

    @Column(nullable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
