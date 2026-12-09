package ru.fit231.lab5.security

import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import ru.fit231.lab5.application.AuthService

@Configuration
class AdminSetup {
    @Bean
    fun provisionAdmin(
        auth: AuthService,
        @Value("\${ADMIN_EMAIL:}") email: String,
        @Value("\${ADMIN_PASSWORD:}") password: String
    ) = ApplicationRunner {
        if (email.isNotBlank() || password.isNotBlank()) {
            require(email.isNotBlank() && password.isNotBlank()) { "Set both ADMIN_EMAIL and ADMIN_PASSWORD" }
            auth.createAdmin(email, password)
        }
    }
}
