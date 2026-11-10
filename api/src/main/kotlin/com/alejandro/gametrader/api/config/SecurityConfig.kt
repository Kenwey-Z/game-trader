package com.alejandro.gametrader.api.config

import com.alejandro.gametrader.api.security.JwtAuthFilter
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

// Reglas de acceso: qué rutas son públicas, cuáles necesitan token, y dónde entra el filtro JWT
@Configuration
@EnableWebSecurity
class SecurityConfig(private val jwtAuthFilter: JwtAuthFilter) {

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            // API sin sesiones ni formularios: cada petición se identifica con su token
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                it
                    // Público: registro, login, catálogo y fotos
                    .requestMatchers(HttpMethod.POST, "/api/auth/registro", "/api/auth/login").permitAll()
                    .requestMatchers(
                        HttpMethod.GET,
                        "/api/anuncios",
                        "/api/anuncios/{id}",
                        "/api/plataformas",
                        "/api/productos",
                        "/api/fotos/{id}",
                    ).permitAll()
                    .requestMatchers("/error").permitAll()
                    // Todo lo demás necesita token
                    .anyRequest().authenticated()
            }
            .exceptionHandling { it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)) }
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter::class.java)

        return http.build()
    }

    // Evita que Spring Boot registre el filtro JWT una segunda vez fuera de Spring Security
    @Bean
    fun desactivarRegistroDobleJwt(filtro: JwtAuthFilter): FilterRegistrationBean<JwtAuthFilter> =
        FilterRegistrationBean(filtro).apply { isEnabled = false }
}
