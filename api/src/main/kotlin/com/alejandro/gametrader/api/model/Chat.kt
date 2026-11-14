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

// Conversación del chat entre dos usuarios. usuario1 es siempre el de id menor, para que cada pareja
// tenga una sola conversación
@Entity
@Table(name = "conversacion")
class Conversacion(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario1_id", nullable = false)
    var usuario1: Usuario,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario2_id", nullable = false)
    var usuario2: Usuario,

    // Sirve para ordenar la lista de conversaciones, con la más reciente arriba
    @Column(name = "fecha_ultimo_mensaje", nullable = false)
    var fechaUltimoMensaje: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
) {
    fun participa(usuarioId: Long): Boolean = usuario1.id == usuarioId || usuario2.id == usuarioId

    fun otroUsuario(usuarioId: Long): Usuario = if (usuario1.id == usuarioId) usuario2 else usuario1
}

// Un mensaje de una conversación. leido pasa a true cuando el otro usuario abre la conversación.
// Si es un aviso de oferta, lleva la oferta enlazada y en texto el importe
@Entity
@Table(name = "mensaje")
class Mensaje(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversacion_id", nullable = false)
    var conversacion: Conversacion,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id", nullable = false)
    var autor: Usuario,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var tipo: TipoMensaje = TipoMensaje.TEXTO,

    // Null en los mensajes de texto, o si la oferta se borró (por ejemplo, al borrar su anuncio)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "oferta_id")
    var oferta: Oferta? = null,

    @Column(nullable = false, length = 1000)
    var texto: String,

    @Column(nullable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    @Column(nullable = false)
    var leido: Boolean = false,

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
