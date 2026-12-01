package dev.winestore.wine

import org.springframework.data.jpa.domain.Specification
import java.math.BigDecimal

object WineSpecs {

    fun filter(type: WineType?, country: String?, minPrice: BigDecimal?, maxPrice: BigDecimal?): Specification<Wine> =
        Specification { root, _, cb ->
            val predicates = listOfNotNull(
                type?.let { cb.equal(root.get<WineType>("type"), it) },
                country?.takeIf { it.isNotBlank() }
                    ?.let { cb.equal(cb.lower(root.get<String>("country")), it.trim().lowercase()) },
                minPrice?.let { cb.greaterThanOrEqualTo(root.get<BigDecimal>("price"), it) },
                maxPrice?.let { cb.lessThanOrEqualTo(root.get<BigDecimal>("price"), it) },
            )
            cb.and(*predicates.toTypedArray())
        }
}
