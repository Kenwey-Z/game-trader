package com.alejandro.gametrader.api.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

// Usuario de la app. El rol ADMIN lo usa la app de gestión; un usuario bloqueado no puede usar la API
@Entity
@Table(name = "usuario")
class Usuario(
    @Column(nullable = false, length = 100)
    var nombre: String,

    @Column(nullable = false, unique = true, length = 150)
    var email: String,

    @Column(name = "contrasena_hash", nullable = false)
    var contrasenaHash: String,

    @Column(length = 100)
    var ciudad: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var rol: Rol = Rol.USUARIO,

    @Column(nullable = false)
    var bloqueado: Boolean = false,

    // Si es false, nadie puede hacer ofertas nuevas sobre los objetos de su biblioteca
    @Column(name = "acepta_ofertas_biblioteca", nullable = false)
    var aceptaOfertasBiblioteca: Boolean = true,

    // Personalización del perfil: nombre del archivo de la foto y biografía corta
    var foto: String? = null,

    @Column(length = 300)
    var biografia: String? = null,

    @Column(name = "fecha_registro", nullable = false, updatable = false)
    var fechaRegistro: LocalDateTime = LocalDateTime.now(),

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)
