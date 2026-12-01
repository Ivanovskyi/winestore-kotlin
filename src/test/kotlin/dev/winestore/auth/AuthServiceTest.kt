package dev.winestore.auth

import dev.winestore.common.ConflictException
import dev.winestore.common.UnauthorizedException
import dev.winestore.testUser
import dev.winestore.user.User
import dev.winestore.user.UserRepository
import io.mockk.Called
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.security.crypto.password.PasswordEncoder
import java.time.LocalDate

class AuthServiceTest {

    private val users = mockk<UserRepository>()
    private val encoder = mockk<PasswordEncoder>()
    private val jwt = mockk<JwtService>()

    private val service = AuthService(users, encoder, jwt)

    private val user = testUser(1L, BIRTH)
    private val token = TokenResponse("token", 3600)

    @Test
    fun `register - success`() {
        val saved = slot<User>()
        every { users.existsByEmail("test@example.com") } returns false
        every { encoder.encode("password123") } returns "hashed"
        every { users.save(capture(saved)) } returns user
        every { jwt.issue(user) } returns token

        val result = service.register(RegisterRequest("test@example.com", "password123", BIRTH))

        assertThat(result).isEqualTo(token)
        assertThat(saved.captured.passwordHash).isEqualTo("hashed")
        assertThat(saved.captured.birthDate).isEqualTo(BIRTH)
        verify { jwt.issue(user) }
    }

    @Test
    fun `register - duplicate email - throws ConflictException`() {
        every { users.existsByEmail("test@example.com") } returns true

        assertThrows<ConflictException> {
            service.register(RegisterRequest("test@example.com", "password123", BIRTH))
        }

        verify(exactly = 0) { users.save(any<User>()) }
    }

    @Test
    fun `register - email is trimmed and lowercased`() {
        val saved = slot<User>()
        every { users.existsByEmail("test@example.com") } returns false
        every { encoder.encode("password123") } returns "hashed"
        every { users.save(capture(saved)) } returns user
        every { jwt.issue(user) } returns token

        service.register(RegisterRequest("  Test@Example.COM  ", "password123", BIRTH))

        assertThat(saved.captured.email).isEqualTo("test@example.com")
    }

    @Test
    fun `login - success`() {
        every { users.findByEmail("test@example.com") } returns user
        every { encoder.matches("password123", "hash") } returns true
        every { jwt.issue(user) } returns token

        assertThat(service.login(LoginRequest("test@example.com", "password123"))).isEqualTo(token)
    }

    @Test
    fun `login - user not found - throws UnauthorizedException`() {
        every { users.findByEmail("test@example.com") } returns null

        assertThrows<UnauthorizedException> { service.login(LoginRequest("test@example.com", "password123")) }

        verify { encoder wasNot Called }
    }

    @Test
    fun `login - wrong password - throws UnauthorizedException`() {
        every { users.findByEmail("test@example.com") } returns user
        every { encoder.matches("wrongpassword", "hash") } returns false

        assertThrows<UnauthorizedException> { service.login(LoginRequest("test@example.com", "wrongpassword")) }

        verify { jwt wasNot Called }
    }

    @Test
    fun `login - email is trimmed and lowercased`() {
        every { users.findByEmail("test@example.com") } returns user
        every { encoder.matches(any(), any()) } returns true
        every { jwt.issue(user) } returns token

        service.login(LoginRequest("  Test@Example.COM  ", "password123"))

        verify { users.findByEmail("test@example.com") }
    }

    private companion object {
        val BIRTH: LocalDate = LocalDate.of(1990, 1, 1)
    }
}
