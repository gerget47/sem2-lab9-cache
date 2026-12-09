package ru.fit231.lab5.domain

import java.time.LocalDateTime

enum class OrderStatus {
    PENDING, CONFIRMED, DELIVERED, CANCELLED;

    fun canChangeTo(next: OrderStatus): Boolean = when (this) {
        PENDING -> next == CONFIRMED || next == CANCELLED
        CONFIRMED -> next == DELIVERED || next == CANCELLED
        DELIVERED, CANCELLED -> false
    }
}

data class Order(
    val id: Long,
    val user: User,
    val status: OrderStatus,
    val createdAt: LocalDateTime,
    val dishes: List<Dish>
)

interface OrderRepositoryPort {
    fun findAll(userId: Long?, status: OrderStatus?): List<Order>
    fun findById(id: Long): Order?
    fun create(userId: Long, dishIds: Set<Long>): Order
    fun updateStatus(id: Long, current: OrderStatus, next: OrderStatus): Order?
}
