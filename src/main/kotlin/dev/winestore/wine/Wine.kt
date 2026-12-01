package dev.winestore.wine

import dev.winestore.common.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.math.BigDecimal

enum class WineType { RED, WHITE, ROSE, SPARKLING, DESSERT }

@Entity
@Table(name = "wines")
class Wine(
    @Column(nullable = false)
    var name: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var type: WineType,

    @Column(nullable = false)
    var country: String,

    var region: String? = null,

    var vintage: Int? = null,

    @Column(nullable = false, precision = 10, scale = 2)
    var price: BigDecimal,

    @Column(nullable = false)
    var stock: Int,

    @Column(columnDefinition = "text")
    var description: String? = null,
) : BaseEntity() {

    /** Optimistic lock: prevents overselling under concurrent orders. */
    @Version
    var version: Long? = null
        protected set
}
