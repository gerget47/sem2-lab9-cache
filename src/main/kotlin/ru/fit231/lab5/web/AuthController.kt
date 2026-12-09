package ru.fit231.lab5.web

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse

import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import ru.fit231.lab5.application.AuthService

data class RegisterRequest(
    @field:NotBlank @field:Email @field:Size(max = 255) val email: String?,
    @field:NotBlank @field:Size(min = 6, max = 72) val password: String?,
    @field:NotBlank val name: String?
)

data class LoginRequest(
    @field:NotBlank @field:Email @field:Size(max = 255) val email: String?,
    @field:NotBlank val password: String?
)

@RestController
@RequestMapping("/auth")
class AuthController(private val auth: AuthService) {
    @Operation(summary = "Зарегистрировать пользователя")
    @ApiResponse(responseCode = "201", description = "Пользователь создан", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "409", description = "Email уже занят")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@Valid @RequestBody request: RegisterRequest) =
        auth.register(requireNotNull(request.email), requireNotNull(request.password), requireNotNull(request.name))

    @Operation(summary = "Войти и получить JWT")
    @ApiResponse(responseCode = "200", description = "JWT выдан", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Неверные данные для входа")
    @PostMapping("/login")
    fun login(@Valid @RequestBody request: LoginRequest) =
        auth.login(requireNotNull(request.email), requireNotNull(request.password))
}
