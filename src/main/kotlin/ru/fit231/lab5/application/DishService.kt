package ru.fit231.lab5.application

import org.slf4j.LoggerFactory
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Caching
import org.springframework.stereotype.Service
import ru.fit231.lab5.domain.Dish
import ru.fit231.lab5.domain.DishRepositoryPort

@Service
class DishService(private val repository: DishRepositoryPort) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun list(namePart: String?) = repository.findAll(namePart)

    fun find(id: Long) = repository.findById(id) ?: throw NotFoundException("Dish", id)

    @CacheEvict(cacheNames = ["dishes"], key = "#result.restaurantId")
    fun create(dish: Dish): Dish {
        val saved = repository.create(dish) ?: throw NotFoundException("Restaurant", dish.restaurantId)
        logger.atInfo().addKeyValue("event", "dish_created").addKeyValue("id", saved.id).log("Dish created")
        return saved
    }

    @CacheEvict(cacheNames = ["dishes"], key = "#result.restaurantId")
    fun update(id: Long, dish: Dish) =
        repository.update(dish.copy(id = id)) ?: throw NotFoundException("Dish", id)

    @Caching(evict = [
        CacheEvict(cacheNames = ["dishes"], key = "#result"),
        CacheEvict(cacheNames = ["restaurants"], allEntries = true)
    ])
    fun delete(id: Long): Long {
        val restaurantId = repository.delete(id) ?: throw NotFoundException("Dish", id)
        logger.atInfo().addKeyValue("event", "dish_deleted").addKeyValue("id", id).log("Dish deleted")
        return restaurantId
    }
}
