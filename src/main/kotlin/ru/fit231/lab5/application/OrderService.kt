package ru.fit231.lab5.application

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import ru.fit231.lab5.domain.Order
import ru.fit231.lab5.domain.OrderRepositoryPort
import ru.fit231.lab5.domain.OrderStatus

@Service
class OrderService(private val repository: OrderRepositoryPort) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun list(userId: Long?, status: OrderStatus?) = repository.findAll(userId, status)

    fun find(id: Long) = repository.findById(id) ?: throw NotFoundException("Order", id)

    fun create(userId: Long, dishIds: Set<Long?>): Order {
        val selected = dishIds.filterNotNull().toSet()
        if (selected.isEmpty() || selected.size != dishIds.size || selected.any { it <= 0 }) {
            throw InvalidOrderException("dishIds", "Enter valid dish IDs")
        }
        val saved = repository.create(userId, selected)
        logger.atInfo().addKeyValue("event", "order_created").addKeyValue("id", saved.id).log("Order created")
        return saved
    }

    fun updateStatus(id: Long, next: OrderStatus): Order {
        val order = find(id)
        if (!order.status.canChangeTo(next)) {
            throw InvalidOrderStateException("Cannot change status from ${order.status} to $next")
        }

        val updated = repository.updateStatus(id, order.status, next)
        if (updated == null) {
            find(id)
            throw InvalidOrderStateException("Order status changed during update")
        }
        logger.atInfo().addKeyValue("event", "order_status_changed").addKeyValue("id", id)
            .addKeyValue("status", next).log("Order status changed")
        return updated
    }

}
