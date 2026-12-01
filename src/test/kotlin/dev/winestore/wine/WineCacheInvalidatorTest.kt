package dev.winestore.wine

import io.mockk.Called
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.springframework.cache.Cache
import org.springframework.cache.CacheManager
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager

class WineCacheInvalidatorTest {

    private val cacheManager = mockk<CacheManager>()
    private val byId = mockk<Cache>(relaxUnitFun = true)
    private val search = mockk<Cache>(relaxUnitFun = true)

    private val invalidator = WineCacheInvalidator(cacheManager)

    @BeforeEach
    fun setUp() {
        every { cacheManager.getCache(WineCaches.BY_ID) } returns byId
        every { cacheManager.getCache(WineCaches.SEARCH) } returns search
    }

    @Test
    fun `outside a transaction - evicts immediately - given wines and all search pages`() {
        invalidator.evictAfterCommit(listOf(1L, 2L))

        verify { byId.evict(1L) }
        verify { byId.evict(2L) }
        verify { search.clear() }
    }

    @Test
    fun `inside a transaction - nothing is evicted until the commit`() {
        withSynchronization {
            invalidator.evictAfterCommit(listOf(1L))

            verify { byId wasNot Called }
            verify { search wasNot Called }

            TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }

            verify { byId.evict(1L) }
            verify { search.clear() }
        }
    }

    @Test
    fun `inside a transaction that rolls back - cache is left untouched`() {
        withSynchronization {
            invalidator.evictAfterCommit(listOf(1L))

            TransactionSynchronizationManager.getSynchronizations()
                .forEach { it.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK) }

            verify { byId wasNot Called }
            verify { search wasNot Called }
        }
    }

    @Test
    fun `Redis failure is swallowed and does not skip the remaining eviction`() {
        every { byId.evict(1L) } throws IllegalStateException("redis down")

        assertDoesNotThrow { invalidator.evictAfterCommit(listOf(1L)) }

        verify { search.clear() }
    }

    private fun withSynchronization(block: () -> Unit) {
        TransactionSynchronizationManager.initSynchronization()
        try {
            block()
        } finally {
            TransactionSynchronizationManager.clearSynchronization()
        }
    }
}
