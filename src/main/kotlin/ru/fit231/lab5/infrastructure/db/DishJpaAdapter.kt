package ru.fit231.lab5.infrastructure.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import ru.fit231.lab5.domain.Dish
import ru.fit231.lab5.domain.DishRepositoryPort
import java.math.BigDecimal

@Entity
@Table(name = "dishes")
class DishEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
    @Column(nullable = false, columnDefinition = "text")
    var name: String = "",
    @Column(nullable = false, columnDefinition = "text")
    var description: String = "",
    @Column(nullable = false, columnDefinition = "numeric")
    var price: BigDecimal = BigDecimal.ZERO,
    @Column(nullable = false)
    var isAvailable: Boolean = true,
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "restaurant_id", nullable = false)
    var restaurant: RestaurantEntity? = null,
    @Column(name = "restaurant_id", nullable = false, insertable = false, updatable = false)
    var restaurantId: Long = 0
) {
    fun toDomain() = Dish(requireNotNull(id), name, description, price, isAvailable, restaurantId)
}

interface DishJpaRepository : JpaRepository<DishEntity, Long> {
    fun findAllByOrderByIdAsc(): List<DishEntity>

    @Query("select d from DishEntity d where locate(lower(:namePart), lower(d.name)) > 0 order by d.id")
    fun findByNamePart(namePart: String): List<DishEntity>
}

@Repository
class DishJpaAdapter(
    private val repository: DishJpaRepository,
    private val restaurants: RestaurantJpaRepository
) : DishRepositoryPort {
    override fun findAll(namePart: String?): List<Dish> =
        (if (namePart.isNullOrEmpty()) repository.findAllByOrderByIdAsc() else repository.findByNamePart(namePart))
            .map { it.toDomain() }

    override fun findById(id: Long) = repository.findById(id).orElse(null)?.toDomain()

    @Transactional
    override fun create(dish: Dish): Dish? {
        val restaurant = restaurants.findById(dish.restaurantId).orElse(null) ?: return null
        val entity = DishEntity(
            name = dish.name,
            description = dish.description,
            price = dish.price,
            isAvailable = dish.isAvailable,
            restaurant = restaurant,
            restaurantId = dish.restaurantId
        )
        return repository.save(entity).toDomain()
    }

    @Transactional
    override fun update(dish: Dish): Dish? {
        val entity = repository.findById(dish.id).orElse(null) ?: return null
        entity.name = dish.name
        entity.description = dish.description
        entity.price = dish.price
        entity.isAvailable = dish.isAvailable
        return entity.toDomain()
    }

    @Transactional
    override fun delete(id: Long): Long? {
        val entity = repository.findById(id).orElse(null) ?: return null
        repository.delete(entity)
        return entity.restaurantId
    }
}
