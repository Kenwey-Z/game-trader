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

// Estado de una portada propuesta por un usuario: pendiente hasta que un administrador la aprueba, la rechaza o la
// sustituye por otra suya (desde la app de gestión)
enum class EstadoPropuesta { PENDIENTE, APROBADA, RECHAZADA, SUSTITUIDA }

// Portada que un usuario sube para un juego del catálogo que no tiene. La API solo las crea; las revisa la app de
// gestión, que es la que la pasa a caratula_juego si se aprueba
@Entity
@Table(name = "caratula_propuesta")
class CaratulaPropuesta(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "juego_id", nullable = false)
    var juego: JuegoCatalogo,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    var usuario: Usuario,

    // JPG de 300 px, ya reducido por la API
    @Column(nullable = false, columnDefinition = "MEDIUMBLOB")
    var imagen: ByteArray,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var estado: EstadoPropuesta = EstadoPropuesta.PENDIENTE,

    @Column(nullable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)

// Lo completa que está una copia, para la etiqueta de la ficha retro. Se calcula, no se guarda: precintado es la
// conservación "sin abrir", completo (CIB) es con caja y manual, "con caja" es con caja pero sin manual, y suelto es
// sin caja. Los mismos valores que la app
enum class Completitud { SUELTO, CON_CAJA, COMPLETO, PRECINTADO }

fun completitud(conservacion: EstadoConservacion, incluyeCaja: Boolean, incluyeManual: Boolean): Completitud = when {
    conservacion == EstadoConservacion.SIN_ABRIR -> Completitud.PRECINTADO
    incluyeCaja && incluyeManual -> Completitud.COMPLETO
    incluyeCaja -> Completitud.CON_CAJA
    else -> Completitud.SUELTO
}
