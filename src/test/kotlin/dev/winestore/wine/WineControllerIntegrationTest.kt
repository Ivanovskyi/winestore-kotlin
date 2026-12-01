package dev.winestore.wine

import dev.winestore.AbstractIntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put

class WineControllerIntegrationTest : AbstractIntegrationTest() {

    @Test
    fun `search wines without auth returns page`() {
        mockMvc.get("/api/wines?page=0&size=10").andExpect {
            status { isOk() }
            jsonPath("$.content") { isArray() }
        }
    }

    @Test
    fun `search wines with filters returns filtered results`() {
        mockMvc.get("/api/wines?type=RED&country=France&minPrice=10&maxPrice=50&page=0&size=10").andExpect {
            status { isOk() }
            jsonPath("$.content") { isArray() }
        }
    }

    @Test
    fun `get wine by id without auth returns wine`() {
        val wine = newWine(5)

        mockMvc.get("/api/wines/${wine.persistedId}").andExpect {
            status { isOk() }
            jsonPath("$.id") { value(wine.persistedId) }
            jsonPath("$.name") { value("Test Wine") }
            jsonPath("$.price") { exists() }
        }
    }

    @Test
    fun `get wine by id not found returns 404`() {
        mockMvc.get("/api/wines/99999").andExpect { status { isNotFound() } }
    }

    @Test
    fun `create wine as admin returns created`() {
        mockMvc.post("/api/admin/wines") {
            with(asAdmin())
            contentType = MediaType.APPLICATION_JSON
            content = WINE_JSON
        }.andExpect {
            status { isCreated() }
            jsonPath("$.id") { exists() }
            jsonPath("$.name") { value("Test Wine") }
        }
    }

    @Test
    fun `create wine with invalid price returns bad request`() {
        mockMvc.post("/api/admin/wines") {
            with(asAdmin())
            contentType = MediaType.APPLICATION_JSON
            content = WINE_JSON.replace("25.99", "0")
        }.andExpect { status { isBadRequest() } }
    }

    @Test
    fun `update wine as admin returns updated`() {
        val wine = newWine(5)

        mockMvc.put("/api/admin/wines/${wine.persistedId}") {
            with(asAdmin())
            contentType = MediaType.APPLICATION_JSON
            content = UPDATED_WINE_JSON
        }.andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Updated Wine") }
        }
    }

    @Test
    fun `delete wine as admin returns no content`() {
        val wine = newWine(5)

        mockMvc.delete("/api/admin/wines/${wine.persistedId}") { with(asAdmin()) }
            .andExpect { status { isNoContent() } }

        mockMvc.get("/api/wines/${wine.persistedId}").andExpect { status { isNotFound() } }
    }

    @Test
    fun `create wine as user returns forbidden`() {
        mockMvc.post("/api/admin/wines") {
            with(asUser(newUser()))
            contentType = MediaType.APPLICATION_JSON
            content = WINE_JSON
        }.andExpect { status { isForbidden() } }
    }

    private companion object {
        const val WINE_JSON = """
            {
                "name": "Test Wine",
                "type": "RED",
                "country": "Italy",
                "region": "Tuscany",
                "vintage": 2020,
                "price": 25.99,
                "stock": 100,
                "description": "A test wine"
            }
        """

        const val UPDATED_WINE_JSON = """
            {
                "name": "Updated Wine",
                "type": "RED",
                "country": "France",
                "region": "Bordeaux",
                "vintage": 2019,
                "price": 35.99,
                "stock": 50,
                "description": "Updated description"
            }
        """
    }
}
