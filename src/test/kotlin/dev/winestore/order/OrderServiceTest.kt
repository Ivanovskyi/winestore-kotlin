package dev.winestore.order

import dev.winestore.cart.CartItemRepository
import dev.winestore.common.BadRequestException
import dev.winestore.common.ConflictException
import dev.winestore.common.ForbiddenOperationException
import dev.winestore.common.NotFoundException
import dev.winestore.payment.PaymentResult
import dev.winestore.payment.PaymentService
import dev.winestore.testCartItem
import dev.winestore.testOrder
import dev.winestore.testUser
import dev.winestore.testWine
import dev.winestore.user.UserRepository
import dev.winestore.wine.WineCacheInvalidator
import dev.winestore.wine.WineRepository
import io.mockk.Called
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.test.util.ReflectionTestUtils
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Optional

class OrderServiceTest {

    private val orders = mockk<OrderRepository>()
    private val cartItems = mockk<CartItemRepository>()
    private val users = mockk<UserRepository>()
    private val wines = mockk<WineRepository>()
    private val payments = mockk<PaymentService>()
    private val wineCache = mockk<WineCacheInvalidator>(relaxUnitFun = true)

    private val service = OrderService(orders, cartItems, users, wines, payments, wineCache)

    private fun stubSave() {
        every { orders.save(any<Order>()) } answers {
            firstArg<Order>().also { ReflectionTestUtils.setField(it, "id", 1L) }
        }
    }

    // ---------- checkout ----------

    @Test
    fun `checkout - success - stock deducted, cart cleared, cache evicted`() {
        val wine = testWine(1L, 10)
        every { users.findById(1L) } returns Optional.of(testUser(1L, ADULT_BIRTH))
        every { cartItems.findByUserId(1L) } returns listOf(testCartItem(1L, 1L, wine, 2))
        every { cartItems.deleteAllByUserId(1L) } just Runs
        stubSave()

        val result = service.checkout(1L)

        assertThat(wine.stock).isEqualTo(8)
        assertThat(result.total).isEqualByComparingTo("20.00")
        assertThat(result.items).hasSize(1)
        verify { orders.save(any<Order>()) }
        verify { cartItems.deleteAllByUserId(1L) }
        verify { wineCache.evictAfterCommit(listOf(1L)) }
    }

    @Test
    fun `checkout - user not found - throws NotFoundException`() {
        every { users.findById(1L) } returns Optional.empty()

        assertThrows<NotFoundException> { service.checkout(1L) }

        verify { cartItems wasNot Called }
    }

    @Test
    fun `checkout - underage - throws ForbiddenOperationException`() {
        every { users.findById(1L) } returns Optional.of(testUser(1L, LocalDate.of(2015, 1, 1)))

        assertThrows<ForbiddenOperationException> { service.checkout(1L) }

        verify { cartItems wasNot Called }
    }

    @Test
    fun `checkout - empty cart - throws BadRequestException`() {
        every { users.findById(1L) } returns Optional.of(testUser(1L, ADULT_BIRTH))
        every { cartItems.findByUserId(1L) } returns emptyList()

        assertThrows<BadRequestException> { service.checkout(1L) }
    }

    @Test
    fun `checkout - insufficient stock - throws ConflictException, nothing saved or evicted`() {
        every { users.findById(1L) } returns Optional.of(testUser(1L, ADULT_BIRTH))
        every { cartItems.findByUserId(1L) } returns listOf(testCartItem(1L, 1L, testWine(1L, 1), 5))

        assertThrows<ConflictException> { service.checkout(1L) }

        verify(exactly = 0) { orders.save(any<Order>()) }
        verify { wineCache wasNot Called }
    }

    @Test
    fun `checkout - exactly 18 years old - allowed`() {
        every { users.findById(1L) } returns Optional.of(testUser(1L, LocalDate.now().minusYears(18)))
        every { cartItems.findByUserId(1L) } returns listOf(testCartItem(1L, 1L, testWine(1L, 10), 2))
        every { cartItems.deleteAllByUserId(1L) } just Runs
        stubSave()

        assertThat(service.checkout(1L).id).isEqualTo(1L)
    }

    // ---------- pay ----------

    @Test
    fun `pay - success`() {
        val order = testOrder(1L, 1L, OrderStatus.NEW, "20.00")
        every { orders.findByIdAndUserId(1L, 1L) } returns order
        every { payments.charge(1L, BigDecimal("20.00")) } returns PaymentResult(true, "Payment successful")

        val result = service.pay(1L, 1L)

        assertThat(order.status).isEqualTo(OrderStatus.PAID)
        assertThat(result.message).isEqualTo("Payment successful")
        verify { wineCache wasNot Called }
    }

    @Test
    fun `pay - order not found - throws NotFoundException`() {
        every { orders.findByIdAndUserId(1L, 1L) } returns null

        assertThrows<NotFoundException> { service.pay(1L, 1L) }
    }

    @Test
    fun `pay - already paid - throws ConflictException`() {
        every { orders.findByIdAndUserId(1L, 1L) } returns testOrder(1L, 1L, OrderStatus.PAID, "20.00")

        assertThrows<ConflictException> { service.pay(1L, 1L) }

        verify { payments wasNot Called }
    }

    @Test
    fun `pay - payment failed - throws ConflictException`() {
        val order = testOrder(1L, 1L, OrderStatus.NEW, "20.00")
        every { orders.findByIdAndUserId(1L, 1L) } returns order
        every { payments.charge(1L, BigDecimal("20.00")) } returns PaymentResult(false, "Card declined")

        assertThrows<ConflictException> { service.pay(1L, 1L) }

        assertThat(order.status).isEqualTo(OrderStatus.NEW)
    }

    // ---------- cancel ----------

    @Test
    fun `cancel - success - stock returned and cache evicted`() {
        val order = testOrder(1L, 1L, OrderStatus.NEW, "0")
        order.addItem(1L, "Test Wine", BigDecimal("10.00"), 2)
        val wine = testWine(1L, 8)
        every { orders.findByIdAndUserId(1L, 1L) } returns order
        every { wines.findAllById(any<Iterable<Long>>()) } returns listOf(wine)

        service.cancel(1L, 1L)

        assertThat(order.status).isEqualTo(OrderStatus.CANCELLED)
        assertThat(wine.stock).isEqualTo(10)
        verify { wineCache.evictAfterCommit(listOf(1L)) }
    }

    @Test
    fun `cancel - order not found - throws NotFoundException`() {
        every { orders.findByIdAndUserId(1L, 1L) } returns null

        assertThrows<NotFoundException> { service.cancel(1L, 1L) }
    }

    @Test
    fun `cancel - already paid - throws ConflictException`() {
        every { orders.findByIdAndUserId(1L, 1L) } returns testOrder(1L, 1L, OrderStatus.PAID, "20.00")

        assertThrows<ConflictException> { service.cancel(1L, 1L) }

        verify(exactly = 0) { wines.findAllById(any<Iterable<Long>>()) }
        verify { wineCache wasNot Called }
    }

    // ---------- list / get ----------

    @Test
    fun `list - returns user orders`() {
        every { orders.findByUserIdOrderByCreatedAtDesc(1L) } returns
            listOf(testOrder(1L, 1L, OrderStatus.NEW, "20.00"))

        val result = service.list(1L)

        assertThat(result).hasSize(1)
        assertThat(result[0].id).isEqualTo(1L)
    }

    @Test
    fun `get - returns user order`() {
        every { orders.findByIdAndUserId(1L, 1L) } returns testOrder(1L, 1L, OrderStatus.NEW, "20.00")

        assertThat(service.get(1L, 1L).id).isEqualTo(1L)
    }

    @Test
    fun `get - order not found - throws NotFoundException`() {
        every { orders.findByIdAndUserId(1L, 1L) } returns null

        assertThrows<NotFoundException> { service.get(1L, 1L) }
    }

    private companion object {
        val ADULT_BIRTH: LocalDate = LocalDate.of(1990, 1, 1)
    }
}
