package ru.fit231.lab5.web

import io.swagger.v3.oas.annotations.security.SecurityRequirement

import com.fasterxml.jackson.annotation.JsonProperty
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import org.springframework.validation.annotation.Validated
import jakarta.validation.constraints.Positive
import ru.fit231.lab5.application.UserService
import ru.fit231.lab5.domain.User
import ru.fit231.lab5.domain.Role

data class UserUpdateRequest(
    @field:NotBlank @field:Email @field:jakarta.validation.constraints.Size(max = 255) val email: String?,
    @field:NotBlank val firstName: String?,
    @field:NotBlank val lastName: String?,
    @param:JsonProperty("isActive") @field:NotNull val isActive: Boolean?
) {
    fun toDomain() = User(0, requireNotNull(email).lowercase(), requireNotNull(firstName), requireNotNull(lastName), requireNotNull(isActive))
}

data class UserResponse(
    val id: Long,
    val email: String,
    val firstName: String,
    val lastName: String,
    @get:JsonProperty("isActive") val isActive: Boolean,
    val role: Role
)

private fun User.toResponse() = UserResponse(id, email, firstName, lastName, isActive, role)

@RestController
@SecurityRequirement(name = "bearerAuth")
@Validated
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/api/v1/users")
class UserController(private val service: UserService) {
    @GetMapping
    fun list() =
        service.list().map { it.toResponse() }

    @GetMapping("/{id}")
    fun find(@PathVariable @Positive id: Long): UserResponse =
        service.find(id).toResponse()

    @PutMapping("/{id}")
    fun update(@PathVariable @Positive id: Long, @Valid @RequestBody request: UserUpdateRequest): UserResponse =
        service.update(id, request.toDomain()).toResponse()

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable @Positive id: Long) {
        service.delete(id)
    }

}
