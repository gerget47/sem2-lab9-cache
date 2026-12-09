package ru.fit231.lab5.security

import jakarta.servlet.DispatcherType
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import ru.fit231.lab5.domain.UserRepositoryPort
import ru.fit231.lab5.web.ErrorResponse
import tools.jackson.databind.ObjectMapper

@Configuration
@EnableMethodSecurity
class SecurityConfig {
    @Bean
    fun passwordEncoder() = BCryptPasswordEncoder()

    @Bean
    fun securityFilterChain(
        http: HttpSecurity, tokens: JwtService, users: UserRepositoryPort, mapper: ObjectMapper
    ): SecurityFilterChain {
        val unauthorized = AuthenticationEntryPoint { _, response, _ ->
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
            writeError(response, mapper, 401, "Unauthorized")
        }
        val forbidden = AccessDeniedHandler { _, response, _ ->
            writeError(response, mapper, 403, "Forbidden")
        }

        return http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .exceptionHandling { it.authenticationEntryPoint(unauthorized).accessDeniedHandler(forbidden) }
            .authorizeHttpRequests {
                it.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                    .requestMatchers("/auth/**").permitAll()
                    .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**",
                        "/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/**").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/restaurants", "/api/v1/restaurants/*",
                        "/api/v1/restaurants/*/dishes", "/api/v1/dishes", "/api/v1/dishes/*").permitAll()
                    .anyRequest().authenticated()
            }
            .addFilterBefore(JwtAuthenticationFilter(tokens, users, unauthorized), UsernamePasswordAuthenticationFilter::class.java)
            .build()
    }

    private fun writeError(response: HttpServletResponse, mapper: ObjectMapper, status: Int, message: String) {
        response.status = status
        response.contentType = MediaType.APPLICATION_JSON_VALUE
        mapper.writeValue(response.outputStream, ErrorResponse(status, message))
    }
}
