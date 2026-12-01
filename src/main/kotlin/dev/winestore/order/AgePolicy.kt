package dev.winestore.order

import java.time.LocalDate

object AgePolicy {

    const val MIN_AGE = 18

    fun isAdult(birthDate: LocalDate, today: LocalDate = LocalDate.now()): Boolean =
        !birthDate.plusYears(MIN_AGE.toLong()).isAfter(today)
}
