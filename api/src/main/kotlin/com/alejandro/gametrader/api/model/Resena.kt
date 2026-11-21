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

// Reseña de un juego: estrellas de media a 5 (guardadas en medias estrellas, de 1 a 10) y un texto opcional.
// Cada usuario reseña un juego una sola vez, y puede cambiar su reseña
@Entity
@Table(name = "resena")
class Resena(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    var usuario: Usuario,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    var producto: Producto,

    @Column(nullable = false)
    var puntuacion: Int,

    @Column(length = 2000)
    var texto: String? = null,

    @Column(nullable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    // Juego del catálogo, si se eligió en el buscador: la reseña enseña su carátula
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "juego_id")
    var juego: JuegoCatalogo? = null,

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)

// Un juego de la lista de deseos de un usuario: algo que busca y todavía no tiene. Puede llevar condiciones opcionales
// (región, completitud mínima y precio máximo): solo avisa de los anuncios y objetos que las cumplen
@Entity
@Table(name = "deseo")
class Deseo(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    var usuario: Usuario,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    var producto: Producto,

    // Juego del catálogo, si se eligió en el buscador
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "juego_id")
    var juego: JuegoCatalogo? = null,

    // Condiciones opcionales: null es "me da igual"
    @Enumerated(EnumType.STRING)
    var region: RegionJuego? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "completitud_minima")
    var completitudMinima: Completitud? = null,

    @Column(name = "precio_maximo", precision = 10, scale = 2)
    var precioMaximo: BigDecimal? = null,

    @Column(nullable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
) {
    // Si una copia (de un anuncio o de una biblioteca) cumple las condiciones. Una copia sin región no cumple un deseo
    // que pide una, y quien pide PAL acepta también la PAL española. La completitud es un mínimo (Suelto < Con caja <
    // Completo < Precintado). Sin precio (un objeto de biblioteca), el precio máximo no se mira
    fun loCumple(regionCopia: RegionJuego?, completitudCopia: Completitud, precio: BigDecimal?): Boolean {
        val pedida = region
        val minima = completitudMinima
        val maximo = precioMaximo
        val regionValida = pedida == null || regionCopia == pedida || (pedida == RegionJuego.PAL && regionCopia == RegionJuego.PAL_ESP)
        val completitudValida = minima == null || completitudCopia >= minima
        val precioValido = maximo == null || precio == null || precio <= maximo
        return regionValida && completitudValida && precioValido
    }
}

// Un "me gusta" de un usuario a una reseña. Como mucho uno por usuario y reseña
@Entity
@Table(name = "me_gusta_resena")
class MeGustaResena(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    var usuario: Usuario,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resena_id", nullable = false)
    var resena: Resena,

    @Column(nullable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)

// Un comentario a una reseña
@Entity
@Table(name = "comentario_resena")
class ComentarioResena(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resena_id", nullable = false)
    var resena: Resena,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    var usuario: Usuario,

    @Column(nullable = false, length = 500)
    var texto: String,

    @Column(nullable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
