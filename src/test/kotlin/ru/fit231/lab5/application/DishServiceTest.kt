package ru.fit231.lab5.application

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.*
import ru.fit231.lab5.domain.*
import java.math.BigDecimal

class DishServiceTest {
    private val repository = mock(DishRepositoryPort::class.java)
    private val service = DishService(repository)
    private val dish = Dish(1, "Морс", "Клюквенный", BigDecimal("120"), true, 2)

    @Test
    fun `передаёт фильтр по имени в репозиторий`() {
        `when`(repository.findAll("морс")).thenReturn(listOf(dish))
        assertEquals(listOf(dish), service.list("морс"))
    }

    @Test
    fun `создаёт блюдо в существующем ресторане`() {
        val draft = dish.copy(id = 0)
        `when`(repository.create(draft)).thenReturn(dish)
        assertEquals(dish, service.create(draft))
        verify(repository).create(draft)
    }

    @Test
    fun `сообщает об отсутствии ресторана при создании блюда`() {
        val draft = dish.copy(id = 0)
        `when`(repository.create(draft)).thenReturn(null)
        assertThrows<NotFoundException> { service.create(draft) }
    }

    @Test
    fun `обновляет блюдо по id из пути`() {
        val update = dish.copy(id = 0, name = "Чай")
        val expected = update.copy(id = dish.id)
        `when`(repository.update(expected)).thenReturn(expected)
        assertEquals(expected, service.update(dish.id, update))
    }

    @Test
    fun `сообщает об отсутствии блюда`() {
        `when`(repository.findById(99)).thenReturn(null)
        assertThrows<NotFoundException> { service.find(99) }
    }
}
