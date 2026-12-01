package dev.winestore.cart

import dev.winestore.AbstractIntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

class CartControllerIntegrationTest : AbstractIntegrationTest() {

    private fun addJson(wineId: Long?, quantity: Int? = null): String {
        val fields = listOfNotNull(wineId?.let { """"wineId": $it""" }, quantity?.let { """"quantity": $it""" })
        return "{${fields.joinToString()}}"
    }

    @Test
    fun `get cart with valid token returns empty cart`() {
        val user = newUser()

        mockMvc.get("/api/cart") { with(asUser(user)) }.andExpect {
            status { isOk() }
            jsonPath("$.items") { isEmpty() }
            jsonPath("$.total") { exists() }
        }
    }

    @Test
    fun `add to cart with valid request returns updated cart`() {
        val user = newUser()
        val wine = newWine(10)

        mockMvc.post("/api/cart/items") {
            with(asUser(user))
            contentType = MediaType.APPLICATION_JSON
            content = addJson(wine.persistedId, 2)
        }.andExpect {
            status { isOk() }
            jsonPath("$.items.length()") { value(1) }
            jsonPath("$.total") { exists() }
        }
    }

    @Test
    fun `add to cart with default quantity returns updated cart`() {
        val user = newUser()
        val wine = newWine(10)

        mockMvc.post("/api/cart/items") {
            with(asUser(user))
            contentType = MediaType.APPLICATION_JSON
            content = addJson(wine.persistedId)
        }.andExpect {
            status { isOk() }
            jsonPath("$.items.length()") { value(1) }
            jsonPath("$.items[0].quantity") { value(1) }
        }
    }

    @Test
    fun `add to cart with non-existent wine returns not found`() {
        mockMvc.post("/api/cart/items") {
            with(asUser(newUser()))
            contentType = MediaType.APPLICATION_JSON
            content = addJson(99999, 1)
        }.andExpect { status { isNotFound() } }
    }

    @Test
    fun `remove from cart with valid wine id returns updated cart`() {
        val user = newUser()
        val wine = newWine(10)

        mockMvc.post("/api/cart/items") {
            with(asUser(user))
            contentType = MediaType.APPLICATION_JSON
            content = addJson(wine.persistedId, 2)
        }.andExpect { status { isOk() } }

        mockMvc.delete("/api/cart/items/${wine.persistedId}") { with(asUser(user)) }.andExpect {
            status { isOk() }
            jsonPath("$.items") { isEmpty() }
        }
    }

    @Test
    fun `get cart without token returns unauthorized`() {
        mockMvc.get("/api/cart").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `add to cart without token returns unauthorized`() {
        mockMvc.post("/api/cart/items") {
            contentType = MediaType.APPLICATION_JSON
            content = addJson(1, 2)
        }.andExpect { status { isUnauthorized() } }
    }
}
