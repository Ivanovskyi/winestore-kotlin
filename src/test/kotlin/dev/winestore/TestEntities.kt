package dev.winestore

import dev.winestore.cart.CartItem
import dev.winestore.order.Order
import dev.winestore.order.OrderStatus
import dev.winestore.user.User
import dev.winestore.wine.Wine
import dev.winestore.wine.WineType
import org.springframework.test.util.ReflectionTestUtils
import java.math.BigDecimal
import java.time.LocalDate

/** Entities with an assigned id, as if they were loaded from the database. */

private fun <T : Any> T.withId(id: Long): T = apply { ReflectionTestUtils.setField(this, "id", id) }

fun testUser(id: Long, birthDate: LocalDate) =
    User(email = "test@example.com", passwordHash = "hash", birthDate = birthDate).withId(id)

fun testWine(id: Long, stock: Int) =
    Wine(name = "Test Wine", type = WineType.RED, country = "France", price = BigDecimal("10.00"), stock = stock)
        .withId(id)

fun testCartItem(id: Long, userId: Long, wine: Wine, quantity: Int) =
    CartItem(userId, wine, quantity).withId(id)

fun testOrder(id: Long, userId: Long, status: OrderStatus, total: String) =
    Order(userId).withId(id).apply {
        ReflectionTestUtils.setField(this, "total", BigDecimal(total))
        this.status = status
    }
