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

// Un objeto de la colección de un usuario, esté o no a la venta. Puede tener una foto (solo su nombre de archivo)
@Entity
@Table(name = "elemento_biblioteca")
class ElementoBiblioteca(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    var usuario: Usuario,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    var producto: Producto,

    // Juego del catálogo, si se eligió al añadirlo. Si el objeto no tiene foto, la app enseña su carátula
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "juego_id")
    var juego: JuegoCatalogo? = null,

    // Región de la copia: la del juego del catálogo, o la que indique el vendedor (opcional)
    @Enumerated(EnumType.STRING)
    var region: RegionJuego? = null,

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

    @Column(length = 500)
    var comentario: String? = null,

    var foto: String? = null,

    // Juego favorito: como mucho 4 por usuario, que salen los primeros en su biblioteca
    @Column(nullable = false)
    var destacado: Boolean = false,

    @Column(name = "fecha_alta", nullable = false, updatable = false)
    var fechaAlta: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
