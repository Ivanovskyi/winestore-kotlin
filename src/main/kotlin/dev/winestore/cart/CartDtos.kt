package dev.winestore.cart

import jakarta.validation.constraints.Min
import java.math.BigDecimal

data class AddToCartRequest(
    val wineId: Long,
    @field:Min(1) val quantity: Int = 1,
)

data class CartItemResponse(
    val wineId: Long,
    val name: String,
    val unitPrice: BigDecimal,
    val quantity: Int,
    val subtotal: BigDecimal,
)

data class CartResponse(val items: List<CartItemResponse>, val total: BigDecimal)

fun List<CartItem>.toCartResponse(): CartResponse {
    val lines = map {
        CartItemResponse(
            wineId = it.wine.persistedId,
            name = it.wine.name,
            unitPrice = it.wine.price,
            quantity = it.quantity,
            subtotal = it.wine.price * it.quantity.toBigDecimal(),
        )
    }
    return CartResponse(lines, lines.sumOf { it.subtotal })
}
