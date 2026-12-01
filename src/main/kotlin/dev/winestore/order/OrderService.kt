package dev.winestore.order

import dev.winestore.cart.CartItemRepository
import dev.winestore.common.BadRequestException
import dev.winestore.common.ConflictException
import dev.winestore.common.ForbiddenOperationException
import dev.winestore.common.NotFoundException
import dev.winestore.payment.PaymentService
import dev.winestore.user.UserRepository
import dev.winestore.wine.WineCacheInvalidator
import dev.winestore.wine.WineRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class OrderService(
    private val orders: OrderRepository,
    private val cartItems: CartItemRepository,
    private val users: UserRepository,
    private val wines: WineRepository,
    private val payments: PaymentService,
    private val wineCache: WineCacheInvalidator,
) {

    @Transactional
    fun checkout(userId: Long): OrderResponse {
        val user = users.findByIdOrNull(userId) ?: throw NotFoundException("User not found")
        if (!AgePolicy.isAdult(user.birthDate)) {
            throw ForbiddenOperationException("Purchase available only from ${AgePolicy.MIN_AGE} years old")
        }

        val cart = cartItems.findByUserId(userId)
        if (cart.isEmpty()) throw BadRequestException("Cart is empty")

        val order = Order(userId)
        for (line in cart) {
            val wine = line.wine
            if (wine.stock < line.quantity) {
                throw ConflictException("Not enough '${wine.name}': ${wine.stock} items left")
            }
            wine.stock -= line.quantity
            order.addItem(wine.persistedId, wine.name, wine.price, line.quantity)
        }

        orders.save(order)
        cartItems.deleteAllByUserId(userId)
        wineCache.evictAfterCommit(cart.map { it.wine.persistedId })
        return order.toResponse()
    }

    @Transactional
    fun pay(userId: Long, orderId: Long): PayResponse {
        val order = findOwned(userId, orderId)
        if (order.status != OrderStatus.NEW) {
            throw ConflictException("Order is ${order.status}, payment not possible")
        }

        val result = payments.charge(order.persistedId, order.total)
        if (!result.success) {
            throw ConflictException("Payment failed: ${result.message}")
        }

        order.status = OrderStatus.PAID
        return PayResponse(order.toResponse(), result.message)
    }

    @Transactional
    fun cancel(userId: Long, orderId: Long): OrderResponse {
        val order = findOwned(userId, orderId)
        if (order.status != OrderStatus.NEW) {
            throw ConflictException("Can only cancel unpaid orders")
        }

        // Return the stock in one query; wines deleted in the meantime are simply skipped.
        val returned = order.items.groupBy({ it.wineId }, { it.quantity }).mapValues { it.value.sum() }
        wines.findAllById(returned.keys).forEach { it.stock += returned.getValue(it.persistedId) }
        order.status = OrderStatus.CANCELLED

        wineCache.evictAfterCommit(returned.keys.toList())
        return order.toResponse()
    }

    @Transactional(readOnly = true)
    fun list(userId: Long): List<OrderResponse> =
        orders.findByUserIdOrderByCreatedAtDesc(userId).map { it.toResponse() }

    @Transactional(readOnly = true)
    fun get(userId: Long, orderId: Long): OrderResponse = findOwned(userId, orderId).toResponse()

    /** Other users' orders are reported as "not found" rather than "forbidden", so ids cannot be probed. */
    private fun findOwned(userId: Long, orderId: Long): Order =
        orders.findByIdAndUserId(orderId, userId) ?: throw NotFoundException("Order $orderId not found")
}
