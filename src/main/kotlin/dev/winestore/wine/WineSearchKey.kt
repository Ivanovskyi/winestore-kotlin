package dev.winestore.wine

import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import java.math.BigDecimal
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Builds the Redis key of a catalog search. Equivalent filters ("France" / " france ", 30 / 30.00)
 * share one entry, and user input is URL-encoded so it cannot inject extra key fields.
 */
object WineSearchKey {

    /** Static so that it can be called from SpEL: `T(dev.winestore.wine.WineSearchKey).of(...)`. */
    @JvmStatic
    fun of(
        type: WineType?,
        country: String?,
        minPrice: BigDecimal?,
        maxPrice: BigDecimal?,
        pageable: Pageable,
    ): String = listOf(
        "type=${type?.name.orEmpty()}",
        "country=${country.normalized()}",
        "min=${minPrice.plain()}",
        "max=${maxPrice.plain()}",
        "page=${if (pageable.isPaged) "${pageable.pageNumber},${pageable.pageSize}" else "unpaged"}",
        "sort=${pageable.sort.asKey()}",
    ).joinToString("|")

    private fun String?.normalized() = if (isNullOrBlank()) "" else encode(trim().lowercase())

    private fun BigDecimal?.plain() = this?.stripTrailingZeros()?.toPlainString().orEmpty()

    private fun Sort.asKey() = joinToString(",") {
        "${encode(it.property)}:${it.direction}:${it.isIgnoreCase}:${it.nullHandling}"
    }

    private fun encode(value: String) = URLEncoder.encode(value, StandardCharsets.UTF_8)
}
