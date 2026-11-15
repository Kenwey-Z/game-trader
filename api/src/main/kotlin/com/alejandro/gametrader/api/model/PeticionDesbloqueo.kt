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

// Petición de un usuario bloqueado para que le desbloqueen la cuenta. La responde el administrador desde el
// panel de escritorio; el usuario ve cómo va al intentar iniciar sesión
@Entity
@Table(name = "peticion_desbloqueo")
class PeticionDesbloqueo(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    var usuario: Usuario,

    @Column(nullable = false, length = 1000)
    var mensaje: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var estado: EstadoPeticion = EstadoPeticion.PENDIENTE,

    // Lo que contesta el administrador al rechazarla (opcional). El usuario lo ve
    @Column(length = 500)
    var respuesta: String? = null,

    @Column(nullable = false, updatable = false)
    var fecha: LocalDateTime = LocalDateTime.now(),

    @Column(name = "fecha_respuesta")
    var fechaRespuesta: LocalDateTime? = null,

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
