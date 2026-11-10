package com.pdl.ticketdrop.controller.exception

import com.pdl.ticketdrop.exception.InvalidCredentialsException
import com.pdl.ticketdrop.exception.InvalidOrderStateException
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.exception.SaleNotOpenException
import com.pdl.ticketdrop.exception.SeatUnavailableException
import com.pdl.ticketdrop.exception.ValidationException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(ValidationException::class)
    fun handleValidation(e: ValidationException) = problem(HttpStatus.BAD_REQUEST, e)

    @ExceptionHandler(InvalidCredentialsException::class)
    fun handleInvalidCredentials(e: InvalidCredentialsException) = problem(HttpStatus.UNAUTHORIZED, e)

    @ExceptionHandler(InvalidOrderStateException::class)
    fun handleInvalidOrderState(e: InvalidOrderStateException) = problem(HttpStatus.CONFLICT, e)

    @ExceptionHandler(NotFoundException::class)
    fun handleNotFound(e: NotFoundException) = problem(HttpStatus.NOT_FOUND, e)

    @ExceptionHandler(SaleNotOpenException::class)
    fun handleSaleNotOpen(e: SaleNotOpenException) = problem(HttpStatus.CONFLICT, e)

    @ExceptionHandler(SeatUnavailableException::class)
    fun handleSeatUnavailable(e: SeatUnavailableException): ResponseEntity<ProblemDetail> =
        problem(HttpStatus.CONFLICT, e).also { it.body!!.setProperty("seatIds", e.eventSeatIds) }

    private fun problem(status: HttpStatus, e: RuntimeException): ResponseEntity<ProblemDetail> =
        ResponseEntity.status(status).body(ProblemDetail.forStatusAndDetail(status, e.message ?: status.reasonPhrase))
}
