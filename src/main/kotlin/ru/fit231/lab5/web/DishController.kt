package ru.fit231.lab5.web

import io.swagger.v3.oas.annotations.security.SecurityRequirement

import com.fasterxml.jackson.annotation.JsonProperty
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import org.springframework.validation.annotation.Validated
import jakarta.validation.constraints.Positive
import ru.fit231.lab5.application.DishService
import ru.fit231.lab5.domain.Dish
import java.math.BigDecimal

data class DishRequest(
    @field:NotBlank val name: String?,
    @field:NotBlank val description: String?,
    @field:NotNull @field:Positive val price: BigDecimal?,
    @param:JsonProperty("isAvailable") @field:NotNull val isAvailable: Boolean?
) {
    fun toDomain(restaurantId: Long = 0) = Dish(0, requireNotNull(name), requireNotNull(description), requireNotNull(price), requireNotNull(isAvailable), restaurantId)
}

data class DishResponse(
    val id: Long,
    val name: String,
    val description: String,
    val price: BigDecimal,
    @get:JsonProperty("isAvailable") val isAvailable: Boolean,
    val restaurantId: Long
)

internal fun Dish.toResponse() = DishResponse(id, name, description, price, isAvailable, restaurantId)

@RestController
@Validated
@RequestMapping("/api/v1/dishes")
class DishController(private val service: DishService) {
    @GetMapping
    fun list(@RequestParam(required = false) namePart: String?) =
        service.list(namePart).map { it.toResponse() }

    @GetMapping("/{id}")
    fun find(@PathVariable @Positive id: Long): DishResponse =
        service.find(id).toResponse()

    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{id}")
    fun update(@PathVariable @Positive id: Long, @Valid @RequestBody request: DishRequest): DishResponse =
        service.update(id, request.toDomain()).toResponse()

    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable @Positive id: Long) {
        service.delete(id)
    }

}
