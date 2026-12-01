package dev.winestore.wine

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import java.math.BigDecimal

class WineSearchKeyTest {

    private val page = PageRequest.of(0, 20, Sort.by("name"))

    private fun key(
        type: WineType? = null,
        country: String? = null,
        min: String? = null,
        max: String? = null,
        pageable: Pageable = page,
    ) = WineSearchKey.of(type, country, min?.let(::BigDecimal), max?.let(::BigDecimal), pageable)

    @Test
    fun `equivalent filters share one key - case, whitespace, trailing zeros, blank country`() {
        val a = key(WineType.RED, "France", "10", "30.00")
        val b = key(WineType.RED, "  france ", "10.0", "30")

        assertThat(a).isEqualTo(b)
        assertThat(key(country = "   ")).isEqualTo(key(country = null))
    }

    @Test
    fun `different filters produce different keys`() {
        val base = key(WineType.RED, "France", "10", "30")

        assertThat(key(WineType.WHITE, "France", "10", "30")).isNotEqualTo(base)
        assertThat(key(WineType.RED, "Italy", "10", "30")).isNotEqualTo(base)
        assertThat(key(WineType.RED, "France", "11", "30")).isNotEqualTo(base)
        assertThat(key(WineType.RED, "France", "10", "31")).isNotEqualTo(base)
    }

    @Test
    fun `page number, page size and sort are part of the key`() {
        val base = key()

        assertThat(key(pageable = PageRequest.of(1, 20, Sort.by("name")))).isNotEqualTo(base)
        assertThat(key(pageable = PageRequest.of(0, 50, Sort.by("name")))).isNotEqualTo(base)
        assertThat(key(pageable = PageRequest.of(0, 20, Sort.by("price")))).isNotEqualTo(base)
        assertThat(key(pageable = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "name")))).isNotEqualTo(base)
    }

    @Test
    fun `min and max price are not interchangeable`() {
        assertThat(key(min = "10")).isNotEqualTo(key(max = "10"))
    }

    @Test
    fun `a country containing key delimiters cannot collide with a different query`() {
        val injected = key(country = "x|min=1")
        val genuine = key(country = "x", min = "1")

        assertThat(injected).isNotEqualTo(genuine)
    }

    @Test
    fun `unpaged requests get their own key`() {
        assertThat(key(pageable = Pageable.unpaged())).isNotEqualTo(key())
    }
}
