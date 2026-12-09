package ru.fit231.lab5.application

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.*
import ru.fit231.lab5.domain.*

class RestaurantServiceTest {
    private val repository = mock(RestaurantRepositoryPort::class.java)
    private val service = RestaurantService(repository)
    private val restaurant = Restaurant(1, "Бегемаг", "ул Красная 3")

    @Test
    fun `возвращает ресторан по id`() {
        `when`(repository.findById(restaurant.id)).thenReturn(restaurant)
        assertEquals(restaurant, service.find(restaurant.id))
    }

    @Test
    fun `сообщает об отсутствии ресторана`() {
        `when`(repository.findById(99)).thenReturn(null)
        assertThrows<NotFoundException> { service.find(99) }
    }

    @Test
    fun `создаёт ресторан с новым именем`() {
        val draft = restaurant.copy(id = 0)
        `when`(repository.findByName(draft.name)).thenReturn(null)
        `when`(repository.create(draft)).thenReturn(restaurant)
        assertEquals(restaurant, service.create(draft))
        verify(repository).create(draft)
    }

    @Test
    fun `блокирует повторное имя ресторана`() {
        val draft = restaurant.copy(id = 0)
        `when`(repository.findByName(draft.name)).thenReturn(restaurant)
        assertThrows<AlreadyExistsException> { service.create(draft) }
        verify(repository, never()).create(draft)
    }

    @Test
    fun `отличает пустое меню от отсутствующего ресторана`() {
        `when`(repository.findMenu(1)).thenReturn(emptyList())
        `when`(repository.findMenu(99)).thenReturn(null)
        assertEquals(emptyList<Dish>(), service.menu(1))
        assertThrows<NotFoundException> { service.menu(99) }
    }
}
