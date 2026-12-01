package dev.winestore.payment

import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Service
import java.math.BigDecimal

private val log = LoggerFactory.getLogger(FakePaymentService::class.java)

@Service
@Profile("!stripe")
class FakePaymentService : PaymentService {

    override fun charge(orderId: Long, amount: BigDecimal): PaymentResult {
        log.info("[FAKE PAYMENT] order {} amount {} paid", orderId, amount)
        return PaymentResult(success = true, message = "Purchase successful")
    }
}
