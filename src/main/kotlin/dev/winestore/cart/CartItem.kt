package dev.winestore.cart

import dev.winestore.common.BaseEntity
import dev.winestore.wine.Wine
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table

@Entity
@Table(name = "cart_items")
class CartItem(
    @Column(nullable = false)
    var userId: Long,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wine_id")
    var wine: Wine,

    @Column(nullable = false)
    var quantity: Int,
) : BaseEntity()
