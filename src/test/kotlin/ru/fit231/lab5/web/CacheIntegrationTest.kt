package ru.fit231.lab5.web

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.cache.CacheManager
import org.springframework.cache.interceptor.SimpleKey
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import org.testcontainers.containers.GenericContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import ru.fit231.lab5.application.DishService
import ru.fit231.lab5.application.RestaurantService
import ru.fit231.lab5.domain.Dish
import ru.fit231.lab5.domain.Restaurant
import ru.fit231.lab5.domain.RestaurantRepositoryPort
import java.math.BigDecimal
import java.util.UUID

@SpringBootTest(properties = ["spring.cache.type=redis"])
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class CacheIntegrationTest {
    class RedisContainer : GenericContainer<RedisContainer>("redis:7-alpine")

    companion object {
        @JvmField
        @Container
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:17-alpine")

        @JvmField
        @Container
        val redisContainer = RedisContainer().withExposedPorts(6379)

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            val secret = UUID.randomUUID().toString() + UUID.randomUUID()
            registry.add("jwt.secret") { secret }
            registry.add("spring.data.redis.host") { redisContainer.host }
            registry.add("spring.data.redis.port") { redisContainer.firstMappedPort }
        }
    }

    @Autowired private lateinit var restaurants: RestaurantService
    @Autowired private lateinit var dishes: DishService
    @Autowired private lateinit var caches: CacheManager
    @Autowired private lateinit var redis: StringRedisTemplate
    @Autowired private lateinit var jdbc: JdbcTemplate
    @Autowired private lateinit var mvc: MockMvc
    @MockitoSpyBean private lateinit var repository: RestaurantRepositoryPort

    @BeforeEach
    fun clearData() {
        caches.cacheNames.forEach { caches.getCache(it)?.clear() }
    }

    @AfterEach
    fun removeRestaurants() {
        jdbc.update("delete from restaurants")
    }

    @Test
    fun `два запроса списка обращаются к репозиторию один раз`() {
        restaurant()
        repeat(2) {
            mvc.perform(get("/api/v1/restaurants"))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$[0].name").value("Бегемаг"))
        }

        verify(repository, times(1)).findAll()
        assertNotNull(restaurantCache.get(SimpleKey.EMPTY))
        val key = "restaurants::SimpleKey []"
        assertTrue(requireNotNull(redis.opsForValue().get(key)).contains("Бегемаг"))
        assertTrue(redis.getExpire(key) in 590L..600L)
    }

    @Test
    fun `создание ресторана очищает список и карточки`() {
        val existing = restaurant()
        restaurants.find(existing.id)
        restaurants.list()

        restaurant("Второй ресторан")

        assertNull(restaurantCache.get(SimpleKey.EMPTY))
        assertNull(restaurantCache.get(existing.id))
        assertEquals(2, restaurants.list().size)
    }

    @Test
    fun `обновление ресторана очищает кэш и возвращает новый адрес`() {
        val existing = restaurant()
        assertEquals(existing, restaurants.find(existing.id))

        val updated = restaurants.update(existing.id, existing.copy(address = "ул Мира 7"))

        assertNull(restaurantCache.get(existing.id))
        assertEquals(updated, restaurants.find(existing.id))
        assertEquals(updated, restaurantCache.get(existing.id)?.get())
    }

    @Test
    fun `меню читается из Redis а добавление и обновление очищают только меню своего ресторана`() {
        val first = restaurant()
        val second = restaurant("Второй ресторан")

        assertTrue(restaurants.menu(first.id).isEmpty())
        assertTrue(restaurants.menu(first.id).isEmpty())
        verify(repository, times(1)).findMenu(first.id)
        restaurants.menu(second.id)

        val dish = dishes.create(Dish(0, "Морс", "Клюквенный", BigDecimal("120"), true, first.id))
        assertNull(dishCache.get(first.id))
        assertNotNull(dishCache.get(second.id))
        assertEquals(dish, restaurants.menu(first.id).single())
        assertEquals(dish, restaurants.menu(first.id).single())
        verify(repository, times(2)).findMenu(first.id)
        assertTrue(redis.getExpire("dishes::${first.id}") in 290L..300L)

        dishes.update(dish.id, dish.copy(name = "Чай"))
        assertNull(dishCache.get(first.id))
        assertNotNull(dishCache.get(second.id))
        assertEquals("Чай", restaurants.menu(first.id).single().name)
    }

    @Test
    fun `удаление блюда очищает меню и кэш ресторанов`() {
        val existing = restaurant()
        val dish = dishes.create(Dish(0, "Чай", "Чёрный", BigDecimal("100"), true, existing.id))
        restaurants.menu(existing.id)
        restaurants.list()

        dishes.delete(dish.id)

        assertNull(dishCache.get(existing.id))
        assertNull(restaurantCache.get(SimpleKey.EMPTY))
        assertTrue(restaurants.menu(existing.id).isEmpty())
    }

    @Test
    fun `удаление ресторана очищает меню и карточку ресторана`() {
        val existing = restaurant()
        restaurants.find(existing.id)
        restaurants.menu(existing.id)

        restaurants.delete(existing.id)

        assertNull(restaurantCache.get(existing.id))
        assertNull(dishCache.get(existing.id))
        mvc.perform(get("/api/v1/restaurants/{id}/dishes", existing.id))
            .andExpect(status().isNotFound)
        assertNull(dishCache.get(existing.id))
    }

    private val restaurantCache get() = requireNotNull(caches.getCache("restaurants"))
    private val dishCache get() = requireNotNull(caches.getCache("dishes"))

    private fun restaurant(name: String = "Бегемаг") =
        restaurants.create(Restaurant(0, name, "ул Красная 3"))
}
