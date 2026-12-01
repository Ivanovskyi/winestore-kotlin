package dev.winestore.config

import org.springframework.cache.annotation.CachingConfigurer
import org.springframework.cache.annotation.EnableCaching
import org.springframework.cache.interceptor.CacheErrorHandler
import org.springframework.cache.interceptor.LoggingCacheErrorHandler
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered

/** Redis is optional at runtime: cache errors are logged and the request falls back to the database. */
@Configuration
@EnableCaching(order = Ordered.LOWEST_PRECEDENCE - 1)
class CachingSupportConfig : CachingConfigurer {

    override fun errorHandler(): CacheErrorHandler = LoggingCacheErrorHandler()
}
