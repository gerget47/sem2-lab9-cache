package ru.fit231.lab5

import io.swagger.v3.oas.annotations.OpenAPIDefinition
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType
import io.swagger.v3.oas.annotations.info.Info
import io.swagger.v3.oas.annotations.security.SecurityScheme

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration
import org.springframework.cache.annotation.EnableCaching

@SpringBootApplication(exclude = [UserDetailsServiceAutoConfiguration::class])
@EnableCaching
@OpenAPIDefinition(info = Info(title = "Food Delivery API", version = "1.0"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
class Lab5Application

fun main(args: Array<String>) {
    runApplication<Lab5Application>(*args)
}
