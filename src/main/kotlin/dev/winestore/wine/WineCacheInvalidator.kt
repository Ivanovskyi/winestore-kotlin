package dev.winestore.wine

import org.slf4j.LoggerFactory
import org.springframework.cache.Cache
import org.springframework.cache.CacheManager
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager

private val log = LoggerFactory.getLogger(WineCacheInvalidator::class.java)

@Component
class WineCacheInvalidator(private val cacheManager: CacheManager) {

    /**
     * Evicts the given wines and all cached search pages once the current transaction has committed
     * (immediately if there is none), so a concurrent reader cannot re-cache the old row.
     */
    fun evictAfterCommit(wineIds: Collection<Long>) {
        val ids = wineIds.toList()
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(object : TransactionSynchronization {
                override fun afterCommit() = evictNow(ids)
            })
        } else {
            evictNow(ids)
        }
    }

    private fun evictNow(ids: List<Long>) {
        evictQuietly(WineCaches.BY_ID) { cache -> ids.forEach { cache.evict(it) } }
        evictQuietly(WineCaches.SEARCH) { cache -> cache.clear() }
    }

    /** A cache failure must never fail the request: stale data is bounded by the TTL. */
    private fun evictQuietly(cacheName: String, action: (Cache) -> Unit) {
        try {
            cacheManager.getCache(cacheName)?.let(action)
        } catch (e: RuntimeException) {
            log.warn("Could not evict cache '{}'; stale data is possible until the TTL expires: {}", cacheName, e.toString())
        }
    }
}
