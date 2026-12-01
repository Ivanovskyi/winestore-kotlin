package dev.winestore.order

import dev.winestore.common.userId
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/orders")
class OrderController(private val orders: OrderService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun checkout(@AuthenticationPrincipal jwt: Jwt) = orders.checkout(jwt.userId)

    @GetMapping
    fun list(@AuthenticationPrincipal jwt: Jwt) = orders.list(jwt.userId)

    @GetMapping("/{id}")
    fun get(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: Long) = orders.get(jwt.userId, id)

    @PostMapping("/{id}/pay")
    fun pay(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: Long) = orders.pay(jwt.userId, id)

    @PostMapping("/{id}/cancel")
    fun cancel(@AuthenticationPrincipal jwt: Jwt, @PathVariable id: Long) = orders.cancel(jwt.userId, id)
}
