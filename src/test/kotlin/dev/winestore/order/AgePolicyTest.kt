package dev.winestore.order

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.LocalDate

class AgePolicyTest {

    private val today = LocalDate.of(2026, 11, 19)

    @Test
    fun `exactly 18 years today - allowed`() {
        assertThat(AgePolicy.isAdult(LocalDate.of(2008, 11, 19), today)).isTrue()
    }

    @Test
    fun `one day before 18 years - not allowed`() {
        assertThat(AgePolicy.isAdult(LocalDate.of(2008, 11, 20), today)).isFalse()
    }

    @Test
    fun `adult - allowed`() {
        assertThat(AgePolicy.isAdult(LocalDate.of(1985, 5, 1), today)).isTrue()
    }
}
