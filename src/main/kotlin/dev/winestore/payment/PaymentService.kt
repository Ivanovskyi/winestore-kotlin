package dev.winestore.payment

import java.math.BigDecimal

data class PaymentResult(val success: Boolean, val message: String)

interface PaymentService {

    fun charge(orderId: Long, amount: BigDecimal): PaymentResult
}
