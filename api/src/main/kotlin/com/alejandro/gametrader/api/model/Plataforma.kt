package com.alejandro.gametrader.api.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "plataforma")
class Plataforma(
    @Column(nullable = false, unique = true, length = 80)
    var nombre: String,

    @Column(nullable = false, length = 80)
    var fabricante: String,

    var anio: Int? = null,

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
