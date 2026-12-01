package dev.winestore.wine

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import java.io.Serializable
import java.math.BigDecimal

data class WineRequest(
    @field:NotBlank val name: String,
    val type: WineType,
    @field:NotBlank val country: String,
    val region: String? = null,
    @field:Min(1800) @field:Max(2100) val vintage: Int? = null,
    @field:DecimalMin("0.01") val price: BigDecimal,
    @field:Min(0) val stock: Int,
    val description: String? = null,
) {

    fun toEntity() = Wine(
        name = name.trim(),
        type = type,
        country = country.trim(),
        region = region,
        vintage = vintage,
        price = price,
        stock = stock,
        description = description,
    )

    fun applyTo(wine: Wine) {
        wine.name = name.trim()
        wine.type = type
        wine.country = country.trim()
        wine.region = region
        wine.vintage = vintage
        wine.price = price
        wine.stock = stock
        wine.description = description
    }
}

/** [Serializable]: instances are stored in Redis with JDK serialization. */
data class WineResponse(
    val id: Long,
    val name: String,
    val type: WineType,
    val country: String,
    val region: String?,
    val vintage: Int?,
    val price: BigDecimal,
    val stock: Int,
    val description: String?,
) : Serializable

fun Wine.toResponse() = WineResponse(
    id = persistedId,
    name = name,
    type = type,
    country = country,
    region = region,
    vintage = vintage,
    price = price,
    stock = stock,
    description = description,
)
