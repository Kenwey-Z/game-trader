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

// Solicitud de amistad de un usuario (solicitante) a otro (destinatario). Al aceptarla, son amigos
@Entity
@Table(name = "amistad")
class Amistad(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitante_id", nullable = false)
    var solicitante: Usuario,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destinatario_id", nullable = false)
    var destinatario: Usuario,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var estado: EstadoAmistad = EstadoAmistad.PENDIENTE,

    @Column(nullable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
) {
    // El otro usuario de la amistad, visto desde el usuario indicado
    fun otroUsuario(usuarioId: Long): Usuario = if (solicitante.id == usuarioId) destinatario else solicitante
}
