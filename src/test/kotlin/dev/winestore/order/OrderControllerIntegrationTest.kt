package dev.winestore.order

import dev.winestore.AbstractIntegrationTest
import dev.winestore.user.User
import dev.winestore.wine.Wine
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

class OrderControllerIntegrationTest : AbstractIntegrationTest() {

    @Test
    fun `checkout with empty cart returns bad request`() {
        mockMvc.post("/api/orders") { with(asUser(newUser())) }.andExpect { status { isBadRequest() } }
    }

    @Test
    fun `checkout with items in cart returns order with items`() {
        val user = newUser()
        addToCart(user, newWine(10), 2)

        mockMvc.post("/api/orders") { with(asUser(user)) }.andExpect {
            status { isCreated() }
            jsonPath("$.id") { exists() }
            jsonPath("$.status") { value("NEW") }
            jsonPath("$.items.length()") { value(1) }
            jsonPath("$.total") { value(20.0) }
        }
    }

    @Test
    fun `list orders with valid token returns orders`() {
        val user = newUser()
        val orderId = checkout(user)

        mockMvc.get("/api/orders") { with(asUser(user)) }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].id") { value(orderId) }
        }
    }

    @Test
    fun `get order with valid token returns order`() {
        val user = newUser()
        val orderId = checkout(user)

        mockMvc.get("/api/orders/$orderId") { with(asUser(user)) }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(orderId) }
            jsonPath("$.status") { value("NEW") }
        }
    }

    @Test
    fun `get order with non-existent id returns not found`() {
        mockMvc.get("/api/orders/99999") { with(asUser(newUser())) }.andExpect { status { isNotFound() } }
    }

    @Test
    fun `get order of another user returns not found`() {
        val orderId = checkout(newUser())

        mockMvc.get("/api/orders/$orderId") { with(asUser(newUser())) }.andExpect { status { isNotFound() } }
    }

    @Test
    fun `pay order with valid id returns pay response`() {
        val user = newUser()
        val orderId = checkout(user)

        mockMvc.post("/api/orders/$orderId/pay") { with(asUser(user)) }.andExpect {
            status { isOk() }
            jsonPath("$.message") { exists() }
            jsonPath("$.order.id") { value(orderId) }
            jsonPath("$.order.status") { value("PAID") }
        }
    }

    @Test
    fun `cancel order with new order returns cancelled order`() {
        val user = newUser()
        val orderId = checkout(user)

        mockMvc.post("/api/orders/$orderId/cancel") { with(asUser(user)) }.andExpect {
            status { isOk() }
            jsonPath("$.status") { value("CANCELLED") }
        }
    }

    @Test
    fun `list orders without token returns unauthorized`() {
        mockMvc.get("/api/orders").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `checkout without token returns unauthorized`() {
        mockMvc.post("/api/orders").andExpect { status { isUnauthorized() } }
    }

    private fun addToCart(user: User, wine: Wine, quantity: Int) {
        mockMvc.post("/api/cart/items") {
            with(asUser(user))
            contentType = MediaType.APPLICATION_JSON
            content = """{"wineId": ${wine.persistedId}, "quantity": $quantity}"""
        }.andExpect { status { isOk() } }
    }

    private fun checkout(user: User): Long {
        addToCart(user, newWine(10), 1)
        return mockMvc.post("/api/orders") { with(asUser(user)) }
            .andExpect { status { isCreated() } }
            .andReturn()
            .jsonId()
    }
}
