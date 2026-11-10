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

// La foto se guarda como archivo en disco; en la base de datos solo va su nombre de archivo
@Entity
@Table(name = "imagen_anuncio")
class ImagenAnuncio(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "anuncio_id", nullable = false)
    var anuncio: Anuncio,

    @Column(nullable = false)
    var ruta: String,

    @Column(nullable = false)
    var orden: Int,

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
