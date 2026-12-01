package dev.winestore.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

// Plain classes instead of data classes: toString() must never print secrets.

@ConfigurationProperties("app.jwt")
class JwtProperties(val secret: String, val ttl: Duration = Duration.ofHours(1))

@ConfigurationProperties("app.admin")
class AdminProperties(val email: String, val password: String)

@ConfigurationProperties("app.cache")
class CacheProperties(
    val wineTtl: Duration = Duration.ofMinutes(10),
    val searchTtl: Duration = Duration.ofMinutes(2),
)
