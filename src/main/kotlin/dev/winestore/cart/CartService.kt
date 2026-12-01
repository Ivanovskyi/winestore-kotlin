package dev.winestore.cart

import dev.winestore.common.ConflictException
import dev.winestore.wine.WineRepository
import dev.winestore.wine.requireById
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Works with the database directly (never with the Redis catalog cache): the stock check must be authoritative.
 */
@Service
class CartService(
    private val items: CartItemRepository,
    private val wines: WineRepository,
) {

    @Transactional(readOnly = true)
    fun get(userId: Long): CartResponse = items.findByUserId(userId).toCartResponse()

    @Transactional
    fun add(userId: Long, req: AddToCartRequest): CartResponse {
        val wine = wines.requireById(req.wineId)
        val item = items.findByUserIdAndWineId(userId, req.wineId) ?: CartItem(userId, wine, quantity = 0)

        val newQuantity = item.quantity + req.quantity
        if (newQuantity > wine.stock) {
            throw ConflictException("Only ${wine.stock} items in stock")
        }

        item.quantity = newQuantity
        items.save(item)
        return items.findByUserId(userId).toCartResponse()
    }

    @Transactional
    fun remove(userId: Long, wineId: Long): CartResponse {
        items.deleteByUserIdAndWineId(userId, wineId)
        return items.findByUserId(userId).toCartResponse()
    }
}
