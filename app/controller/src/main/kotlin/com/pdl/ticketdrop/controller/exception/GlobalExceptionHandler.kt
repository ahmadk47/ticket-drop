package com.pdl.ticketdrop.controller.exception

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
    fun handleValidation(e: ValidationException): ResponseEntity<ProblemDetail> {
        return problem(HttpStatus.BAD_REQUEST, e)
    }

    @ExceptionHandler(InvalidOrderStateException::class)
    fun handleInvalidOrderState(e: InvalidOrderStateException): ResponseEntity<ProblemDetail> {
        return problem(HttpStatus.CONFLICT, e)
    }

    @ExceptionHandler(NotFoundException::class)
    fun handleNotFound(e: NotFoundException): ResponseEntity<ProblemDetail> {
        return problem(HttpStatus.NOT_FOUND, e)
    }

    @ExceptionHandler(SaleNotOpenException::class)
    fun handleSaleNotOpen(e: SaleNotOpenException): ResponseEntity<ProblemDetail> {
        return problem(HttpStatus.CONFLICT, e)
    }

    @ExceptionHandler(SeatUnavailableException::class)
    fun handleSeatUnavailable(e: SeatUnavailableException): ResponseEntity<ProblemDetail> {
        val detail: ProblemDetail = problemDetail(HttpStatus.CONFLICT, e)
        detail.setProperty("seatIds", e.eventSeatIds)
        return ResponseEntity.status(HttpStatus.CONFLICT).body(detail)
    }

    private fun problem(status: HttpStatus, e: RuntimeException): ResponseEntity<ProblemDetail> {
        return ResponseEntity.status(status).body(problemDetail(status, e))
    }

    private fun problemDetail(status: HttpStatus, e: RuntimeException): ProblemDetail {
        var message: String? = e.message
        if (message == null) {
            message = status.reasonPhrase
        }
        return ProblemDetail.forStatusAndDetail(status, message)
    }
}
