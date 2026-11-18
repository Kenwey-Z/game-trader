package com.alejandro.gametrader.api.config

import com.alejandro.gametrader.api.exception.EscritorErrores
import com.alejandro.gametrader.api.security.JwtAuthFilter
import jakarta.servlet.DispatcherType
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
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.security.web.firewall.RequestRejectedHandler

// Reglas de acceso: qué rutas son públicas, cuáles necesitan token, y dónde entra el filtro JWT
@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val jwtAuthFilter: JwtAuthFilter,
    private val escritorErrores: EscritorErrores,
) {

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
                    // Las descargas que se envían por partes (el APK de las actualizaciones) terminan en una segunda
                    // pasada interna asíncrona de la misma petición. Los permisos ya se comprobaron en la primera
                    .dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()
                    // Mis datos necesitan token. Va antes que las rutas públicas de usuarios, porque
                    // "/api/usuarios/{id}" también encajaría con "/api/usuarios/me"
                    .requestMatchers("/api/usuarios/me", "/api/usuarios/me/**").authenticated()
                    // Público: registro, login, catálogo, fotos (también las de perfil), versión, perfiles y bibliotecas
                    .requestMatchers(
                        HttpMethod.POST,
                        "/api/auth/registro",
                        "/api/auth/login",
                        "/api/auth/confirmar",
                        "/api/auth/reenviar-codigo",
                        "/api/auth/desbloqueo",
                    ).permitAll()
                    .requestMatchers(
                        HttpMethod.GET,
                        "/api/anuncios",
                        "/api/anuncios/{id}",
                        "/api/plataformas",
                        "/api/productos",
                        "/api/catalogo/juegos",
                        "/api/catalogo/juegos/{id}",
                        "/api/catalogo/juegos/{id}/caratula",
                        "/api/fotos/{id}",
                        "/api/version",
                        "/api/usuarios/{id}",
                        "/api/usuarios/{id}/biblioteca",
                        "/api/usuarios/{id}/valoraciones",
                        "/api/usuarios/{id}/resenas",
                        "/api/usuarios/{id}/deseos",
                        "/api/usuarios/{id}/foto",
                        "/api/usuarios/disponible",
                        "/api/resenas/{id}",
                        "/api/resenas/{id}/comentarios",
                        "/api/biblioteca/{id}/foto",
                    ).permitAll()
                    .requestMatchers("/error").permitAll()
                    // Todo lo demás necesita token
                    .anyRequest().authenticated()
            }
            // Los errores de seguridad también salen con el formato JSON común, para que la app los muestre
            .exceptionHandling {
                it.authenticationEntryPoint { _, respuesta, _ ->
                    escritorErrores.escribir(respuesta, HttpStatus.UNAUTHORIZED, "Tienes que iniciar sesión")
                }
                it.accessDeniedHandler { _, respuesta, _ ->
                    escritorErrores.escribir(respuesta, HttpStatus.FORBIDDEN, "No tienes permiso para hacer esto")
                }
            }
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter::class.java)

        return http.build()
    }

    // Peticiones con URL mal formada (por ejemplo, con "//"): Spring Security las rechaza antes de todo lo demás
    @Bean
    fun manejarPeticionRechazada(): RequestRejectedHandler = RequestRejectedHandler { _, respuesta, _ ->
        escritorErrores.escribir(respuesta, HttpStatus.BAD_REQUEST, "La dirección de la petición no es válida")
    }

    // Evita que Spring Boot registre el filtro JWT una segunda vez fuera de Spring Security
    @Bean
    fun desactivarRegistroDobleJwt(filtro: JwtAuthFilter): FilterRegistrationBean<JwtAuthFilter> =
        FilterRegistrationBean(filtro).apply { isEnabled = false }
}
