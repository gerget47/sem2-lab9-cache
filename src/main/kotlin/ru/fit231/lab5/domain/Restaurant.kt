package ru.fit231.lab5.domain

data class Restaurant(val id: Long, val name: String, val address: String)

interface RestaurantRepositoryPort {
    fun findAll(): List<Restaurant>
    fun findById(id: Long): Restaurant?
    fun findByName(name: String): Restaurant?
    fun create(restaurant: Restaurant): Restaurant
    fun update(restaurant: Restaurant): Restaurant?
    fun delete(id: Long): Boolean
    fun findMenu(id: Long): List<Dish>?
}
