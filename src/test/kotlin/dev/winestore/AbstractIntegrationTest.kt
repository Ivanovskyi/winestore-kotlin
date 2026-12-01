package dev.winestore

import com.jayway.jsonpath.JsonPath
import dev.winestore.user.User
import dev.winestore.user.UserRepository
import dev.winestore.wine.Wine
import dev.winestore.wine.WineRepository
import dev.winestore.wine.WineType
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.request.RequestPostProcessor
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.context.WebApplicationContext
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

// The test does not depend on environment variables: secrets and the seeded admin are fixed here.
@SpringBootTest(
    properties = [
        "app.jwt.secret=test-only-secret-test-only-secret-test-only-secret",
        "app.admin.email=admin@wine.local",
        "app.admin.password=admin12345",
    ],
)
@Import(TestcontainersConfig::class)
abstract class AbstractIntegrationTest {

    @Autowired
    private lateinit var context: WebApplicationContext

    @Autowired
    private lateinit var users: UserRepository

    @Autowired
    private lateinit var wines: WineRepository

    protected lateinit var mockMvc: MockMvc

    @BeforeEach
    fun setUpMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .apply<DefaultMockMvcBuilder>(springSecurity())
            .build()
    }

    protected fun newUser(): User =
        users.save(User("${UUID.randomUUID()}@example.com", "hash", LocalDate.of(1990, 1, 1)))

    protected fun newWine(stock: Int): Wine =
        wines.save(
            Wine(name = "Test Wine", type = WineType.RED, country = "France", price = BigDecimal("10.00"), stock = stock),
        )

    protected fun asUser(user: User): RequestPostProcessor = token(user.persistedId, "USER")

    protected fun asAdmin(): RequestPostProcessor = token(newUser().persistedId, "ADMIN")

    private fun token(userId: Long, role: String): RequestPostProcessor =
        jwt()
            .jwt { it.subject(userId.toString()).claim("roles", listOf(role)) }
            .authorities(SimpleGrantedAuthority("ROLE_$role"))

    protected fun MvcResult.jsonId(): Long =
        JsonPath.read<Number>(response.contentAsString, "$.id").toLong()
}
