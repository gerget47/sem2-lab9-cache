package ru.fit231.lab5.web

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement

import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import org.springframework.validation.annotation.Validated
import jakarta.validation.constraints.Positive
import ru.fit231.lab5.application.DishService
import ru.fit231.lab5.application.RestaurantService
import ru.fit231.lab5.domain.Restaurant

data class RestaurantRequest(@field:NotBlank val name: String?, @field:NotBlank val address: String?) {
    fun toDomain() = Restaurant(0, requireNotNull(name), requireNotNull(address))
}

data class RestaurantResponse(val id: Long, val name: String, val address: String)

private fun Restaurant.toResponse() = RestaurantResponse(id, name, address)

@RestController
@Validated
@RequestMapping("/api/v1/restaurants")
class RestaurantController(
    private val restaurants: RestaurantService,
    private val dishes: DishService
) {
    @Operation(summary = "Получить список ресторанов")
    @ApiResponse(responseCode = "200", description = "Список ресторанов", useReturnTypeSchema = true)
    @GetMapping
    fun list() = restaurants.list().map { it.toResponse() }

    @GetMapping("/{id}")
    fun find(@PathVariable @Positive id: Long) = restaurants.find(id).toResponse()

    @Operation(summary = "Создать ресторан")
    @ApiResponse(responseCode = "201", description = "Ресторан создан", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", description = "Требуется роль администратора")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: RestaurantRequest) =
        restaurants.create(request.toDomain()).toResponse()

    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @PutMapping("/{id}")
    fun update(@PathVariable @Positive id: Long, @Valid @RequestBody request: RestaurantRequest) =
        restaurants.update(id, request.toDomain()).toResponse()

    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable @Positive id: Long) {
        restaurants.delete(id)
    }

    @GetMapping("/{id}/dishes")
    fun menu(@PathVariable @Positive id: Long) = restaurants.menu(id).map { it.toResponse() }

    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/{restaurantId}/dishes")
    @ResponseStatus(HttpStatus.CREATED)
    fun addDish(@PathVariable @Positive restaurantId: Long, @Valid @RequestBody request: DishRequest) =
        dishes.create(request.toDomain(restaurantId)).toResponse()

}
