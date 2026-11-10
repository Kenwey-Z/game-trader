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

// Foto de un anuncio. El archivo se guarda en disco; en la base de datos solo va su nombre
@Entity
@Table(name = "foto")
class Foto(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "anuncio_id", nullable = false)
    var anuncio: Anuncio,

    @Column(nullable = false)
    var archivo: String,

    // Posición de la foto dentro del anuncio: la 1 es la portada
    @Column(nullable = false)
    var posicion: Int,

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
