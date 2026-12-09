package ru.fit231.lab5.application

import org.slf4j.LoggerFactory
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.cache.annotation.Caching
import org.springframework.stereotype.Service
import ru.fit231.lab5.domain.Dish
import ru.fit231.lab5.domain.Restaurant
import ru.fit231.lab5.domain.RestaurantRepositoryPort

@Service
class RestaurantService(private val repository: RestaurantRepositoryPort) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Cacheable("restaurants")
    fun list(): List<Restaurant> {
        logger.info("Loading restaurant list from PostgreSQL")
        return ArrayList(repository.findAll())
    }

    @Cacheable(cacheNames = ["restaurants"], key = "#p0")
    fun find(id: Long): Restaurant {
        logger.info("Loading restaurant {} from PostgreSQL", id)
        return repository.findById(id) ?: throw NotFoundException("Restaurant", id)
    }

    @CacheEvict(cacheNames = ["restaurants"], allEntries = true)
    fun create(restaurant: Restaurant): Restaurant {
        requireAvailableName(restaurant)
        val saved = repository.create(restaurant)
        logger.atInfo().addKeyValue("event", "restaurant_created").addKeyValue("id", saved.id).log("Restaurant created")
        return saved
    }

    @CacheEvict(cacheNames = ["restaurants"], allEntries = true)
    fun update(id: Long, restaurant: Restaurant): Restaurant {
        if (repository.findById(id) == null) throw NotFoundException("Restaurant", id)
        val updated = restaurant.copy(id = id)
        requireAvailableName(updated)
        return repository.update(updated) ?: throw NotFoundException("Restaurant", id)
    }

    @Caching(evict = [
        CacheEvict(cacheNames = ["restaurants"], allEntries = true),
        CacheEvict(cacheNames = ["dishes"], allEntries = true)
    ])
    fun delete(id: Long) {
        if (!repository.delete(id)) throw NotFoundException("Restaurant", id)
        logger.atInfo().addKeyValue("event", "restaurant_deleted").addKeyValue("id", id).log("Restaurant deleted")
    }

    @Cacheable(cacheNames = ["dishes"], key = "#p0")
    fun menu(id: Long): List<Dish> {
        logger.info("Loading menu for restaurant {} from PostgreSQL", id)
        return ArrayList(repository.findMenu(id) ?: throw NotFoundException("Restaurant", id))
    }

    private fun requireAvailableName(restaurant: Restaurant) {
        val existing = repository.findByName(restaurant.name)
        if (existing != null && existing.id != restaurant.id) {
            throw AlreadyExistsException("Restaurant with this name already exists")
        }
    }
}
