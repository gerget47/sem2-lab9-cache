package ru.fit231.lab5.web

import jakarta.validation.ConstraintViolationException
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.web.ErrorResponse as SpringErrorResponse
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import ru.fit231.lab5.application.*
import java.time.Instant

open class ErrorResponse(val status: Int, val message: String, val timestamp: Instant = Instant.now())

class ValidationErrorResponse(val errors: Map<String, String>) :
    ErrorResponse(400, "Validation failed")

@RestControllerAdvice
class GlobalExceptionHandler {
    private val logger = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(AppException::class)
    fun handleApplication(exception: AppException): ResponseEntity<ErrorResponse> {
        val status = when (exception) {
            is NotFoundException -> HttpStatus.NOT_FOUND
            is AlreadyExistsException -> HttpStatus.CONFLICT
            is InvalidOrderStateException, is InvalidOrderException, is InvalidPasswordException -> HttpStatus.BAD_REQUEST
        }
        if (exception is NotFoundException) {
            logger.atWarn().addKeyValue("event", "resource_not_found").log(exception.message)
        }
        return respond(status, exception.message ?: status.reasonPhrase)
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleFields(exception: MethodArgumentNotValidException): ResponseEntity<ValidationErrorResponse> =
        validation(exception.bindingResult.fieldErrors.associate { it.field to (it.defaultMessage ?: "Invalid value") })

    @ExceptionHandler(InvalidOrderException::class)
    fun handleInvalidOrder(exception: InvalidOrderException) =
        validation(mapOf(exception.field to (exception.message ?: "Invalid value")))

    @ExceptionHandler(InvalidPasswordException::class)
    fun handleInvalidPassword(exception: InvalidPasswordException) =
        validation(mapOf("password" to (exception.message ?: "Invalid password")))

    @ExceptionHandler(BadCredentialsException::class)
    fun unauthorized() = respond(HttpStatus.UNAUTHORIZED, "Invalid email or password")

    @ExceptionHandler(AccessDeniedException::class)
    fun forbidden() = respond(HttpStatus.FORBIDDEN, "Forbidden")

    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraints(exception: ConstraintViolationException): ResponseEntity<ValidationErrorResponse> =
        validation(exception.constraintViolations.associate { it.propertyPath.last().name to it.message })

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun unreadableBody() = respond(HttpStatus.BAD_REQUEST, "Invalid JSON request body")

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun invalidParameter(exception: MethodArgumentTypeMismatchException) =
        validation(mapOf(exception.name to "Invalid value"))

    @ExceptionHandler(Exception::class)
    fun unexpected(exception: Exception): ResponseEntity<ErrorResponse> {
        if (exception is SpringErrorResponse && exception.statusCode.is4xxClientError) {
            val status = exception.statusCode
            val message = HttpStatus.resolve(status.value())?.reasonPhrase ?: "Invalid request"
            return ResponseEntity.status(status).headers(exception.headers)
                .body(ErrorResponse(status.value(), message))
        }
        logger.atError().addKeyValue("event", "unexpected_error").setCause(exception).log("Unexpected application error")
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error")
    }

    private fun validation(errors: Map<String, String>) =
        ResponseEntity.badRequest().body(ValidationErrorResponse(errors))

    private fun respond(status: HttpStatus, message: String) =
        ResponseEntity.status(status).body(ErrorResponse(status.value(), message))
}
