package dev.winestore.auth

import dev.winestore.config.JwtProperties
import dev.winestore.user.User
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class JwtService(private val encoder: JwtEncoder, private val props: JwtProperties) {

    fun issue(user: User): TokenResponse {
        val now = Instant.now()
        val claims = JwtClaimsSet.builder()
            .subject(user.persistedId.toString())
            .issuedAt(now)
            .expiresAt(now + props.ttl)
            .claim("roles", listOf(user.role.name))
            .build()
        val header = JwsHeader.with(MacAlgorithm.HS256).build()
        val token = encoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
        return TokenResponse(token, props.ttl.seconds)
    }
}
