package dev.winestore.auth

import dev.winestore.AbstractIntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.post
import java.util.UUID

class AuthControllerIntegrationTest : AbstractIntegrationTest() {

    private fun register(email: String) = mockMvc.post("/api/auth/register") {
        contentType = MediaType.APPLICATION_JSON
        content = """{"email": "$email", "password": "Password123!", "birthDate": "1990-01-01"}"""
    }

    private fun login(email: String, password: String) = mockMvc.post("/api/auth/login") {
        contentType = MediaType.APPLICATION_JSON
        content = """{"email": "$email", "password": "$password"}"""
    }

    @Test
    fun `register with valid data returns token`() {
        register("${UUID.randomUUID()}@example.com").andExpect {
            status { isCreated() }
            jsonPath("$.accessToken") { exists() }
            jsonPath("$.tokenType") { value("Bearer") }
            jsonPath("$.expiresInSeconds") { exists() }
        }
    }

    @Test
    fun `register with existing email returns conflict`() {
        register("admin@wine.local").andExpect { status { isConflict() } }
    }

    @Test
    fun `register with invalid email returns bad request`() {
        register("invalid-email").andExpect { status { isBadRequest() } }
    }

    @Test
    fun `login with valid credentials returns token`() {
        login("admin@wine.local", "admin12345").andExpect {
            status { isOk() }
            jsonPath("$.accessToken") { exists() }
            jsonPath("$.tokenType") { value("Bearer") }
            jsonPath("$.expiresInSeconds") { exists() }
        }
    }

    @Test
    fun `login with invalid credentials returns unauthorized`() {
        login("admin@wine.local", "wrongpassword").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `login with non-existent user returns unauthorized`() {
        login("nonexistent@example.com", "Password123!").andExpect { status { isUnauthorized() } }
    }
}
