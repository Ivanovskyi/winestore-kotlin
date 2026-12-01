package dev.winestore.cart

import dev.winestore.common.userId
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/cart")
class CartController(private val cart: CartService) {

    @GetMapping
    fun get(@AuthenticationPrincipal jwt: Jwt) = cart.get(jwt.userId)

    @PostMapping("/items")
    fun add(@AuthenticationPrincipal jwt: Jwt, @Valid @RequestBody req: AddToCartRequest) =
        cart.add(jwt.userId, req)

    @DeleteMapping("/items/{wineId}")
    fun remove(@AuthenticationPrincipal jwt: Jwt, @PathVariable wineId: Long) =
        cart.remove(jwt.userId, wineId)
}
