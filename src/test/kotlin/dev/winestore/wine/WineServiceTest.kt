package dev.winestore.wine

import dev.winestore.common.NotFoundException
import dev.winestore.testWine
import io.mockk.Called
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.jpa.domain.Specification
import org.springframework.test.util.ReflectionTestUtils
import java.math.BigDecimal
import java.util.Optional

class WineServiceTest {

    private val wines = mockk<WineRepository>()
    private val cacheInvalidator = mockk<WineCacheInvalidator>(relaxUnitFun = true)

    private val service = WineService(wines, cacheInvalidator)

    private fun request(name: String, type: WineType, country: String, price: String, stock: Int) =
        WineRequest(name = name, type = type, country = country, price = BigDecimal(price), stock = stock)

    @Test
    fun `search - returns paged results`() {
        val pageable = PageRequest.of(0, 10)
        every { wines.findAll(any<Specification<Wine>>(), pageable) } returns
            PageImpl(listOf(testWine(1L, 5)), pageable, 1)

        val result = service.search(null, null, null, null, pageable)

        assertThat(result.totalElements).isEqualTo(1)
        assertThat(result.content[0].name).isEqualTo("Test Wine")
    }

    @Test
    fun `get - returns wine by id`() {
        every { wines.findById(1L) } returns Optional.of(testWine(1L, 5))

        val result = service.get(1L)

        assertThat(result.id).isEqualTo(1L)
        assertThat(result.name).isEqualTo("Test Wine")
    }

    @Test
    fun `get - wine not found - throws NotFoundException`() {
        every { wines.findById(1L) } returns Optional.empty()

        assertThrows<NotFoundException> { service.get(1L) }
    }

    @Test
    fun `create - saves, returns wine and evicts search cache`() {
        every { wines.save(any<Wine>()) } returns testWine(1L, 5)

        val result = service.create(request("Test Wine", WineType.RED, "France", "10.00", 5))

        assertThat(result.id).isEqualTo(1L)
        verify { cacheInvalidator.evictAfterCommit(emptyList()) }
    }

    @Test
    fun `create - trims name and country`() {
        every { wines.save(any<Wine>()) } answers {
            firstArg<Wine>().also { ReflectionTestUtils.setField(it, "id", 1L) }
        }

        val result = service.create(request("  Test Wine  ", WineType.RED, "  France  ", "10.00", 5))

        assertThat(result.name).isEqualTo("Test Wine")
        assertThat(result.country).isEqualTo("France")
    }

    @Test
    fun `update - updates existing wine and evicts its cache entries`() {
        val wine = testWine(1L, 5)
        every { wines.findById(1L) } returns Optional.of(wine)

        service.update(1L, request("Updated Wine", WineType.WHITE, "Italy", "15.00", 10))

        assertThat(wine.name).isEqualTo("Updated Wine")
        assertThat(wine.type).isEqualTo(WineType.WHITE)
        assertThat(wine.country).isEqualTo("Italy")
        assertThat(wine.stock).isEqualTo(10)
        verify { cacheInvalidator.evictAfterCommit(listOf(1L)) }
    }

    @Test
    fun `update - trims name and country`() {
        val wine = testWine(1L, 5)
        every { wines.findById(1L) } returns Optional.of(wine)

        service.update(1L, request("  Updated Wine  ", WineType.WHITE, "  Italy  ", "15.00", 10))

        assertThat(wine.name).isEqualTo("Updated Wine")
        assertThat(wine.country).isEqualTo("Italy")
    }

    @Test
    fun `update - wine not found - throws NotFoundException, cache untouched`() {
        every { wines.findById(1L) } returns Optional.empty()

        assertThrows<NotFoundException> {
            service.update(1L, request("Updated Wine", WineType.WHITE, "Italy", "15.00", 10))
        }

        verify { cacheInvalidator wasNot Called }
    }

    @Test
    fun `delete - deletes existing wine and evicts its cache entries`() {
        every { wines.existsById(1L) } returns true
        every { wines.deleteById(1L) } just Runs

        service.delete(1L)

        verify { wines.deleteById(1L) }
        verify { cacheInvalidator.evictAfterCommit(listOf(1L)) }
    }

    @Test
    fun `delete - wine not found - throws NotFoundException`() {
        every { wines.existsById(1L) } returns false

        assertThrows<NotFoundException> { service.delete(1L) }

        verify(exactly = 0) { wines.deleteById(any<Long>()) }
        verify { cacheInvalidator wasNot Called }
    }
}
