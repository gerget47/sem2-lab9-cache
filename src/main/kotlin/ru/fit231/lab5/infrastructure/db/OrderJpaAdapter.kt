package ru.fit231.lab5.infrastructure.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.JoinTable
import jakarta.persistence.ManyToMany
import jakarta.persistence.ManyToOne
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import ru.fit231.lab5.application.InvalidOrderException
import ru.fit231.lab5.domain.Order
import ru.fit231.lab5.domain.OrderRepositoryPort
import ru.fit231.lab5.domain.OrderStatus
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

@Entity
@Table(name = "orders")
class OrderEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    var status: OrderStatus = OrderStatus.PENDING,
    @Column(nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS),
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    var user: UserEntity? = null,
    @ManyToMany
    @JoinTable(
        name = "order_dishes",
        joinColumns = [JoinColumn(name = "order_id", nullable = false)],
        inverseJoinColumns = [JoinColumn(name = "dish_id", nullable = false)]
    )
    @OrderBy("id ASC")
    var dishes: MutableSet<DishEntity> = linkedSetOf()
) {
    fun toDomain() =
        Order(requireNotNull(id), requireNotNull(user).toDomain(), status, createdAt, dishes.map { it.toDomain() })
}

interface OrderJpaRepository : JpaRepository<OrderEntity, Long> {
    @EntityGraph(attributePaths = ["user", "dishes"])
    fun findWithDetailsById(id: Long): OrderEntity?

    @EntityGraph(attributePaths = ["user", "dishes"])
    @Query("""
        select o from OrderEntity o
        where o.user.id = coalesce(:userId, o.user.id)
          and o.status = coalesce(:status, o.status)
        order by o.id
    """)
    fun findFiltered(userId: Long?, status: OrderStatus?): List<OrderEntity>

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update OrderEntity o set o.status = :next where o.id = :id and o.status = :current")
    fun changeStatus(id: Long, current: OrderStatus, next: OrderStatus): Int
}

@Repository
class OrderJpaAdapter(
    private val repository: OrderJpaRepository,
    private val users: UserJpaRepository,
    private val dishes: DishJpaRepository
) : OrderRepositoryPort {
    override fun findAll(userId: Long?, status: OrderStatus?) =
        repository.findFiltered(userId, status).map { it.toDomain() }

    override fun findById(id: Long) = repository.findWithDetailsById(id)?.toDomain()

    @Transactional
    override fun create(userId: Long, dishIds: Set<Long>): Order {
        val user = users.findById(userId).orElseThrow { InvalidOrderException("userId", "User not found") }
        val selected = dishes.findAllById(dishIds).sortedBy { it.id }
        if (selected.size != dishIds.size) throw InvalidOrderException("dishIds", "Dish not found")
        return repository.save(OrderEntity(user = user, dishes = selected.toMutableSet())).toDomain()
    }

    @Transactional
    override fun updateStatus(id: Long, current: OrderStatus, next: OrderStatus): Order? {
        if (repository.changeStatus(id, current, next) == 0) return null
        return findById(id)
    }
}
