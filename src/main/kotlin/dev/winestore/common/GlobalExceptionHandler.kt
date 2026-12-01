package dev.winestore.common

import org.springframework.dao.DataIntegrityViolationException
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

@RestControllerAdvice
class GlobalExceptionHandler : ResponseEntityExceptionHandler() {

    @ExceptionHandler(ApiException::class)
    fun handleApi(ex: ApiException): ProblemDetail = problem(ex.status, ex.message)

    @ExceptionHandler(OptimisticLockingFailureException::class)
    fun handleLock(): ProblemDetail =
        problem(HttpStatus.CONFLICT, "Data changed by parallel request, please retry")

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleIntegrity(): ProblemDetail =
        problem(HttpStatus.CONFLICT, "Operation violates data integrity")

    private fun problem(status: HttpStatus, detail: String): ProblemDetail =
        ProblemDetail.forStatusAndDetail(status, detail)
}
