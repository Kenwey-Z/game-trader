package com.alejandro.gametrader.api.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import jakarta.persistence.Table

// Consola o sistema al que pertenece un producto: NES, Mega Drive, PlayStation...
@Entity
@Table(name = "plataforma")
class Plataforma(
    @Column(nullable = false, unique = true, length = 80)
    var nombre: String,

    @Column(nullable = false, length = 80)
    var fabricante: String,

    @Column(name = "anio_lanzamiento")
    var anioLanzamiento: Int? = null,

    @OneToMany(mappedBy = "plataforma")
    @OrderBy("id")
    var modelos: MutableList<Modelo> = mutableListOf(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
