package com.alejandro.gametrader.api.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table

// Región de un juego del catálogo: España, resto de Europa (PAL), Norteamérica, Japón y OTRA (lanzado igual en todo
// el mundo). Los mismos valores que la base de datos, la app de gestión y la app
enum class RegionJuego { PAL_ESP, PAL, NTSC_U, NTSC_J, OTRA }

// Un juego del catálogo de juegos físicos (un lanzamiento comercial en una región). Lo rellena el importador de la app
// de gestión; la API solo lo lee. La carátula está aparte, en caratula_juego
@Entity
@Table(name = "juego_catalogo")
class JuegoCatalogo(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plataforma_id", nullable = false)
    var plataforma: Plataforma,

    @Column(nullable = false, length = 150)
    var titulo: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var region: RegionJuego,

    @Column(name = "codigo_serie", length = 60)
    var codigoSerie: String? = null,

    @Column(name = "nombre_original", nullable = false)
    var nombreOriginal: String,

    @Column(name = "tiene_caratula", nullable = false)
    var tieneCaratula: Boolean = false,

    @Id
    var id: Long? = null,
)
