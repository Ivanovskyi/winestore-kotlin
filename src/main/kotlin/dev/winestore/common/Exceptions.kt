package dev.winestore.common

import org.springframework.http.HttpStatus

/** Business error that is returned to the client as an RFC 9457 `ProblemDetail` with [status]. */
sealed class ApiException(val status: HttpStatus, override val message: String) : RuntimeException(message)

class BadRequestException(message: String) : ApiException(HttpStatus.BAD_REQUEST, message)

class UnauthorizedException(message: String) : ApiException(HttpStatus.UNAUTHORIZED, message)

class ForbiddenOperationException(message: String) : ApiException(HttpStatus.FORBIDDEN, message)

class NotFoundException(message: String) : ApiException(HttpStatus.NOT_FOUND, message)

class ConflictException(message: String) : ApiException(HttpStatus.CONFLICT, message)
