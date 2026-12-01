package dev.winestore.common

import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jwt.Jwt

/** Id of the authenticated user, stored in the `sub` claim of the token. */
val Jwt.userId: Long
    get() = requireNotNull(subject) { "JWT subject is missing" }.toLong()

/** [PasswordEncoder.encode] is declared nullable; a well-behaved encoder never returns `null`. */
fun PasswordEncoder.hash(rawPassword: String): String =
    requireNotNull(encode(rawPassword)) { "PasswordEncoder returned null" }
