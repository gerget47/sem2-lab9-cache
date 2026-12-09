package ru.fit231.lab5.infrastructure.cache

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator
import com.fasterxml.jackson.module.kotlin.KotlinModule
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.cache.RedisCacheConfiguration
import org.springframework.data.redis.cache.RedisCacheManager
import org.springframework.data.redis.cache.RedisCacheWriter
import org.springframework.data.redis.cache.BatchStrategies
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer
import org.springframework.data.redis.serializer.RedisSerializationContext
import ru.fit231.lab5.domain.Dish
import ru.fit231.lab5.domain.Restaurant
import java.time.Duration

@Configuration
@ConditionalOnProperty(name = ["spring.cache.type"], havingValue = "redis", matchIfMissing = true)
class CacheConfig {
    @Bean
    @Suppress("DEPRECATION")
    fun cacheManager(factory: RedisConnectionFactory): RedisCacheManager {
        val types = BasicPolymorphicTypeValidator.builder()
            .allowIfSubType(Restaurant::class.java)
            .allowIfSubType(Dish::class.java)
            .allowIfSubType(ArrayList::class.java)
            .allowIfSubType(java.math.BigDecimal::class.java)
            .build()
        val mapper = ObjectMapper()
            .registerModule(KotlinModule.Builder().build())
            .activateDefaultTyping(types, ObjectMapper.DefaultTyping.EVERYTHING)
        val serializer = GenericJackson2JsonRedisSerializer(mapper)
        val defaults = RedisCacheConfiguration.defaultCacheConfig()
            .disableCachingNullValues()
            .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer))

        val writer = RedisCacheWriter.create(factory) { it.immediateWrites().batchStrategy(BatchStrategies.scan(1000)) }
        return RedisCacheManager.builder(writer)
            .cacheDefaults(defaults)
            .withCacheConfiguration("restaurants", defaults.entryTtl(Duration.ofMinutes(10)))
            .withCacheConfiguration("dishes", defaults.entryTtl(Duration.ofMinutes(5)))
            .disableCreateOnMissingCache()
            .transactionAware()
            .build()
    }
}
