package ru.fit231.lab5.application

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.*
import ru.fit231.lab5.domain.*

class UserServiceTest {
    private val repository = mock(UserRepositoryPort::class.java)
    private val service = UserService(repository)
    private val user = User(1, "ivan@example.com", "Иван", "Иванов", true)

    @Test
    fun `создаёт нового пользователя`() {
        val draft = user.copy(id = 0)
        `when`(repository.findByEmail(draft.email)).thenReturn(null)
        `when`(repository.create(draft)).thenReturn(user)
        assertEquals(CreateResult(user, true), service.create(draft))
    }

    @Test
    fun `возвращает существующего пользователя по email`() {
        val draft = user.copy(id = 0)
        `when`(repository.findByEmail(draft.email)).thenReturn(user)
        assertEquals(CreateResult(user, false), service.create(draft))
        verify(repository, never()).create(draft)
    }

    @Test
    fun `отклоняет чужой email при обновлении`() {
        val change = user.copy(email = "other@example.com")
        `when`(repository.findById(user.id)).thenReturn(user)
        `when`(repository.findByEmail(change.email)).thenReturn(change.copy(id = 2))
        assertThrows<AlreadyExistsException> { service.update(user.id, change) }
        verify(repository, never()).update(change)
    }

    @Test
    fun `сообщает об отсутствии пользователя при удалении`() {
        `when`(repository.delete(99)).thenReturn(false)
        assertThrows<NotFoundException> { service.delete(99) }
        verify(repository).delete(99)
    }
}
