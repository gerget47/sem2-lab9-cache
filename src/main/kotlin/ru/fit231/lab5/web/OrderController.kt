package ru.fit231.lab5.web

import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.security.SecurityRequirement

import jakarta.validation.Valid
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*
import org.springframework.validation.annotation.Validated
import jakarta.validation.constraints.Positive
import ru.fit231.lab5.application.OrderService
import ru.fit231.lab5.domain.Order
import ru.fit231.lab5.domain.OrderStatus
import ru.fit231.lab5.domain.Role
import ru.fit231.lab5.domain.User
import java.time.OffsetDateTime
import java.time.ZoneOffset

data class OrderCreateRequest(@field:NotEmpty val dishIds: Set<Long?>?)

data class OrderStatusRequest(@field:NotNull val status: OrderStatus?)

data class OrderResponse(
    val id: Long,
    val userId: Long,
    val status: OrderStatus,
    val createdAt: OffsetDateTime,
    val dishes: List<DishResponse>
)

private fun Order.toResponse() =
    OrderResponse(id, user.id, status, createdAt.atOffset(ZoneOffset.UTC), dishes.map { it.toResponse() })

@RestController
@SecurityRequirement(name = "bearerAuth")
@Validated
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
@RequestMapping("/api/v1/orders")
class OrderController(private val orders: OrderService) {
    @GetMapping
    fun list(@Parameter(hidden = true) @AuthenticationPrincipal user: User, @RequestParam(required = false) status: OrderStatus?) =
        orders.list(user.id.takeUnless { user.role == Role.ADMIN }, status).map { it.toResponse() }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Parameter(hidden = true) @AuthenticationPrincipal user: User, @Valid @RequestBody request: OrderCreateRequest) =
        orders.create(user.id, requireNotNull(request.dishIds)).toResponse()

    @GetMapping("/{id}")
    fun find(@Parameter(hidden = true) @AuthenticationPrincipal user: User, @PathVariable @Positive id: Long): OrderResponse {
        val order = orders.find(id)
        if (user.role != Role.ADMIN && user.id != order.user.id) throw AccessDeniedException("Forbidden")
        return order.toResponse()
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    fun updateStatus(@PathVariable @Positive id: Long, @Valid @RequestBody request: OrderStatusRequest) =
        orders.updateStatus(id, requireNotNull(request.status)).toResponse()

}
