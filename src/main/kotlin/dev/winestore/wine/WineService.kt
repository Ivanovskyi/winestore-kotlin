package dev.winestore.wine

import dev.winestore.common.NotFoundException
import org.springframework.cache.annotation.Cacheable
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

@Service
class WineService(
    private val wines: WineRepository,
    private val cacheInvalidator: WineCacheInvalidator,
) {

    @Cacheable(
        cacheNames = [WineCaches.SEARCH],
        key = "T(dev.winestore.wine.WineSearchKey).of(#type, #country, #minPrice, #maxPrice, #pageable)",
    )
    @Transactional(readOnly = true)
    fun search(
        type: WineType?,
        country: String?,
        minPrice: BigDecimal?,
        maxPrice: BigDecimal?,
        pageable: Pageable,
    ): Page<WineResponse> =
        wines.findAll(WineSpecs.filter(type, country, minPrice, maxPrice), pageable).map { it.toResponse() }

    @Cacheable(cacheNames = [WineCaches.BY_ID], key = "#id")
    @Transactional(readOnly = true)
    fun get(id: Long): WineResponse = wines.requireById(id).toResponse()

    @Transactional
    fun create(req: WineRequest): WineResponse {
        val created = wines.save(req.toEntity()).toResponse()
        cacheInvalidator.evictAfterCommit(emptyList())
        return created
    }

    @Transactional
    fun update(id: Long, req: WineRequest): WineResponse {
        val wine = wines.requireById(id)
        req.applyTo(wine)
        cacheInvalidator.evictAfterCommit(listOf(id))
        return wine.toResponse()
    }

    @Transactional
    fun delete(id: Long) {
        if (!wines.existsById(id)) throw NotFoundException("Wine $id not found")
        wines.deleteById(id)
        cacheInvalidator.evictAfterCommit(listOf(id))
    }
}
