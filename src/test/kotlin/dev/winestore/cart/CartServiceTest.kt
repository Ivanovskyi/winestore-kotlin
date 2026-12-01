package dev.winestore.cart

import dev.winestore.common.ConflictException
import dev.winestore.common.NotFoundException
import dev.winestore.testCartItem
import dev.winestore.testWine
import dev.winestore.wine.WineRepository
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import java.util.Optional

class CartServiceTest {

    private val items = mockk<CartItemRepository>()
    private val wines = mockk<WineRepository>()

    private val service = CartService(items, wines)

    @Test
    fun `get - returns cart for user`() {
        every { items.findByUserId(1L) } returns listOf(testCartItem(1L, 1L, testWine(1L, 5), 2))

        val result = service.get(1L)

        assertThat(result.items).hasSize(1)
        assertThat(result.items[0].name).isEqualTo("Test Wine")
        assertThat(result.items[0].quantity).isEqualTo(2)
        assertThat(result.total).isEqualByComparingTo("20.00")
    }

    @Test
    fun `get - empty cart`() {
        every { items.findByUserId(1L) } returns emptyList()

        val result = service.get(1L)

        assertThat(result.items).isEmpty()
        assertThat(result.total).isEqualTo(BigDecimal.ZERO)
    }

    @Test
    fun `add - new item to cart`() {
        val wine = testWine(1L, 10)
        val saved = slot<CartItem>()
        every { wines.findById(1L) } returns Optional.of(wine)
        every { items.findByUserIdAndWineId(1L, 1L) } returns null
        every { items.save(capture(saved)) } answers { saved.captured }
        every { items.findByUserId(1L) } returns listOf(testCartItem(1L, 1L, wine, 2))

        val result = service.add(1L, AddToCartRequest(wineId = 1L, quantity = 2))

        assertThat(result.items).hasSize(1)
        assertThat(result.items[0].quantity).isEqualTo(2)
        assertThat(saved.captured.quantity).isEqualTo(2)
    }

    @Test
    fun `add - existing item - quantity increased`() {
        val wine = testWine(1L, 10)
        val existing = testCartItem(1L, 1L, wine, 3)
        every { wines.findById(1L) } returns Optional.of(wine)
        every { items.findByUserIdAndWineId(1L, 1L) } returns existing
        every { items.save(existing) } returns existing
        every { items.findByUserId(1L) } returns listOf(existing)

        val result = service.add(1L, AddToCartRequest(wineId = 1L, quantity = 2))

        assertThat(existing.quantity).isEqualTo(5)
        assertThat(result.items[0].quantity).isEqualTo(5)
        verify { items.save(existing) }
    }

    @Test
    fun `add - quantity defaults to 1 when omitted`() {
        assertThat(AddToCartRequest(wineId = 1L).quantity).isEqualTo(1)
    }

    @Test
    fun `add - wine not found - throws NotFoundException`() {
        every { wines.findById(1L) } returns Optional.empty()

        assertThrows<NotFoundException> { service.add(1L, AddToCartRequest(wineId = 1L, quantity = 2)) }

        verify(exactly = 0) { items.save(any<CartItem>()) }
    }

    @Test
    fun `add - exceeds stock - throws ConflictException`() {
        val wine = testWine(1L, 5)
        every { wines.findById(1L) } returns Optional.of(wine)
        every { items.findByUserIdAndWineId(1L, 1L) } returns testCartItem(1L, 1L, wine, 3)

        assertThrows<ConflictException> { service.add(1L, AddToCartRequest(wineId = 1L, quantity = 8)) }

        verify(exactly = 0) { items.save(any<CartItem>()) }
    }

    @Test
    fun `add - exactly at stock limit - allowed`() {
        val wine = testWine(1L, 5)
        every { wines.findById(1L) } returns Optional.of(wine)
        every { items.findByUserIdAndWineId(1L, 1L) } returns null
        every { items.save(any<CartItem>()) } answers { firstArg() }
        every { items.findByUserId(1L) } returns listOf(testCartItem(1L, 1L, wine, 5))

        val result = service.add(1L, AddToCartRequest(wineId = 1L, quantity = 5))

        assertThat(result.items[0].quantity).isEqualTo(5)
        verify { items.save(any<CartItem>()) }
    }

    @Test
    fun `remove - removes item from cart`() {
        every { items.deleteByUserIdAndWineId(1L, 1L) } just Runs
        every { items.findByUserId(1L) } returns emptyList()

        val result = service.remove(1L, 1L)

        assertThat(result.items).isEmpty()
        verify { items.deleteByUserIdAndWineId(1L, 1L) }
    }
}
