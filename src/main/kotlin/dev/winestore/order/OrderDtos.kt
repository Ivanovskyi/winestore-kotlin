package dev.winestore.order

import java.math.BigDecimal
import java.time.Instant

data class OrderItemResponse(val wineId: Long, val name: String, val unitPrice: BigDecimal, val quantity: Int)

data class OrderResponse(
    val id: Long,
    val status: OrderStatus,
    val total: BigDecimal,
    val createdAt: Instant,
    val items: List<OrderItemResponse>,
)

data class PayResponse(val order: OrderResponse, val message: String)

fun Order.toResponse() = OrderResponse(
    id = persistedId,
    status = status,
    total = total,
    createdAt = createdAt,
    items = items.map { OrderItemResponse(it.wineId, it.wineName, it.unitPrice, it.quantity) },
)
