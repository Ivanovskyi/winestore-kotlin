package dev.winestore.order

import dev.winestore.common.BaseEntity
import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant

enum class OrderStatus { NEW, PAID, CANCELLED }

@Entity
@Table(name = "orders")
class Order(
    @Column(nullable = false)
    var userId: Long,
) : BaseEntity() {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: OrderStatus = OrderStatus.NEW

    @Column(nullable = false, precision = 12, scale = 2)
    var total: BigDecimal = BigDecimal.ZERO
        protected set

    @Column(nullable = false)
    var createdAt: Instant = Instant.now()
        protected set

    @OneToMany(mappedBy = "order", cascade = [CascadeType.ALL], orphanRemoval = true)
    @OrderBy("id")
    private var orderItems: MutableList<OrderItem> = mutableListOf()

    val items: List<OrderItem>
        get() = orderItems

    /** Adds a line and keeps [total] in sync. */
    fun addItem(wineId: Long, wineName: String, unitPrice: BigDecimal, quantity: Int) {
        orderItems.add(OrderItem(this, wineId, wineName, unitPrice, quantity))
        total += unitPrice * quantity.toBigDecimal()
    }
}

/** A snapshot of a purchased wine: name and price are copied, so later catalog changes do not affect history. */
@Entity
@Table(name = "order_items")
class OrderItem internal constructor(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    var order: Order,

    @Column(nullable = false)
    var wineId: Long,

    @Column(nullable = false)
    var wineName: String,

    @Column(nullable = false, precision = 10, scale = 2)
    var unitPrice: BigDecimal,

    @Column(nullable = false)
    var quantity: Int,
) : BaseEntity()
