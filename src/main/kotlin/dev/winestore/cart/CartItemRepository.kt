package dev.winestore.cart

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface CartItemRepository : JpaRepository<CartItem, Long> {

    @EntityGraph(attributePaths = ["wine"])
    fun findByUserId(userId: Long): List<CartItem>

    fun findByUserIdAndWineId(userId: Long, wineId: Long): CartItem?

    @Modifying
    @Query("delete from CartItem c where c.userId = :userId and c.wine.id = :wineId")
    fun deleteByUserIdAndWineId(@Param("userId") userId: Long, @Param("wineId") wineId: Long)

    @Modifying
    @Query("delete from CartItem c where c.userId = :userId")
    fun deleteAllByUserId(@Param("userId") userId: Long)
}
