package ru.fit231.lab5.application

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.*
import ru.fit231.lab5.domain.*
import java.time.LocalDateTime

class OrderServiceTest {
    private val repository = mock(OrderRepositoryPort::class.java)
    private val service = OrderService(repository)
    private val order = Order(
        1, User(2, "ivan@example.com", "Иван", "Иванов", true),
        OrderStatus.PENDING, LocalDateTime.of(2026, 1, 1, 12, 0), emptyList()
    )

    @Test
    fun `создаёт заказ с выбранными блюдами`() {
        `when`(repository.create(2, setOf(3, 4))).thenReturn(order)
        assertEquals(order, service.create(2, setOf(3, 4)))
        verify(repository).create(2, setOf(3, 4))
    }

    @Test
    fun `отклоняет пустой заказ до вызова репозитория`() {
        assertThrows<InvalidOrderException> { service.create(2, emptySet()) }
        verifyNoInteractions(repository)
    }

    @Test
    fun `подтверждает новый заказ`() {
        val confirmed = order.copy(status = OrderStatus.CONFIRMED)
        `when`(repository.findById(order.id)).thenReturn(order)
        `when`(repository.updateStatus(order.id, order.status, confirmed.status)).thenReturn(confirmed)
        assertEquals(confirmed, service.updateStatus(order.id, confirmed.status))
    }

    @Test
    fun `запрещает доставку неподтверждённого заказа`() {
        `when`(repository.findById(order.id)).thenReturn(order)
        assertThrows<InvalidOrderStateException> { service.updateStatus(order.id, OrderStatus.DELIVERED) }
        verify(repository, never()).updateStatus(order.id, order.status, OrderStatus.DELIVERED)
    }

    @Test
    fun `сообщает об отсутствии заказа при смене статуса`() {
        `when`(repository.findById(99)).thenReturn(null)
        assertThrows<NotFoundException> { service.updateStatus(99, OrderStatus.CONFIRMED) }
    }
}
