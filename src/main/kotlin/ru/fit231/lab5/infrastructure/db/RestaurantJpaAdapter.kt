package ru.fit231.lab5.infrastructure.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import org.hibernate.exception.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import ru.fit231.lab5.application.AlreadyExistsException
import ru.fit231.lab5.domain.Restaurant
import ru.fit231.lab5.domain.RestaurantRepositoryPort

@Entity
@Table(name = "restaurants")
class RestaurantEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
    @Column(nullable = false, columnDefinition = "text")
    var name: String = "",
    @Column(nullable = false, columnDefinition = "text")
    var address: String = "",
    @OneToMany(mappedBy = "restaurant")
    @OrderBy("id ASC")
    var dishes: MutableList<DishEntity> = mutableListOf()
) {
    fun toDomain() = Restaurant(requireNotNull(id), name, address)
}

interface RestaurantJpaRepository : JpaRepository<RestaurantEntity, Long> {
    fun findAllByOrderByIdAsc(): List<RestaurantEntity>
    fun findByName(name: String): RestaurantEntity?

    @EntityGraph(attributePaths = ["dishes"])
    fun findWithDishesById(id: Long): RestaurantEntity?
}

@Repository
class RestaurantJpaAdapter(private val repository: RestaurantJpaRepository) : RestaurantRepositoryPort {
    override fun findAll() = repository.findAllByOrderByIdAsc().map { it.toDomain() }

    override fun findById(id: Long) = repository.findById(id).orElse(null)?.toDomain()

    override fun findByName(name: String) = repository.findByName(name)?.toDomain()

    override fun create(restaurant: Restaurant) =
        save(RestaurantEntity(name = restaurant.name, address = restaurant.address))

    @Transactional
    override fun update(restaurant: Restaurant): Restaurant? {
        val entity = repository.findById(restaurant.id).orElse(null) ?: return null
        entity.name = restaurant.name
        entity.address = restaurant.address
        return save(entity)
    }

    @Transactional
    override fun delete(id: Long): Boolean {
        val entity = repository.findById(id).orElse(null) ?: return false
        repository.delete(entity)
        return true
    }

    override fun findMenu(id: Long) = repository.findWithDishesById(id)?.dishes?.map { it.toDomain() }

    private fun save(entity: RestaurantEntity): Restaurant {
        try {
            return repository.saveAndFlush(entity).toDomain()
        } catch (exception: DataIntegrityViolationException) {
            val duplicateName = generateSequence<Throwable>(exception) { it.cause }
                .filterIsInstance<ConstraintViolationException>()
                .any { it.constraintName == "uk_restaurants_name" }
            if (duplicateName) throw AlreadyExistsException("Restaurant with this name already exists")
            throw exception
        }
    }
}
