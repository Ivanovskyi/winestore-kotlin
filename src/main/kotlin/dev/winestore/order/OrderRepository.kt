package dev.winestore.order

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository

interface OrderRepository : JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = ["orderItems"])
    fun findByUserIdOrderByCreatedAtDesc(userId: Long): List<Order>

    @EntityGraph(attributePaths = ["orderItems"])
    fun findByIdAndUserId(id: Long, userId: Long): Order?
}
