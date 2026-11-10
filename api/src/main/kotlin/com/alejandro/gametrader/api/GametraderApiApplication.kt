package com.alejandro.gametrader.api

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration
import org.springframework.boot.runApplication

// Se excluye el usuario en memoria que Spring Security crea por defecto: la autenticación es con JWT
@SpringBootApplication(exclude = [UserDetailsServiceAutoConfiguration::class])
class GametraderApiApplication

fun main(args: Array<String>) {
    runApplication<GametraderApiApplication>(*args)
}
