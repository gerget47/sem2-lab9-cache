package ru.fit231.lab5.application

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import ru.fit231.lab5.domain.User
import ru.fit231.lab5.domain.UserRepositoryPort

@Service
class UserService(private val repository: UserRepositoryPort) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun list() = repository.findAll()

    fun find(id: Long) = repository.findById(id) ?: throw NotFoundException("User", id)

    @Synchronized
    fun create(user: User): CreateResult<User> {
        val existing = repository.findByEmail(user.email)
        if (existing != null) return CreateResult(existing, created = false)
        val saved = repository.create(user)
        logger.atInfo().addKeyValue("event", "user_created").addKeyValue("id", saved.id).log("User created")
        return CreateResult(saved, created = true)
    }

    @Synchronized
    fun update(id: Long, user: User): User {
        find(id)
        val existing = repository.findByEmail(user.email)
        if (existing != null && existing.id != id) {
            throw AlreadyExistsException("User with this email already exists")
        }
        return repository.update(user.copy(id = id)) ?: throw NotFoundException("User", id)
    }

    @Synchronized
    fun delete(id: Long) {
        if (!repository.delete(id)) throw NotFoundException("User", id)
        logger.atInfo().addKeyValue("event", "user_deleted").addKeyValue("id", id).log("User deleted")
    }
}
