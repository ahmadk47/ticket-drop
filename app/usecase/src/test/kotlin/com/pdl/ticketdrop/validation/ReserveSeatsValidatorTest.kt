package com.pdl.ticketdrop.validation

import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class ReserveSeatsValidatorTest {

    private val validator = ReserveSeatsValidator()

    @Test
    fun `accepts a valid request`() {
        assertThatCode { validator.validate(ReserveSeatsUseCaseReq(1, listOf(1, 2), "alice")) }
            .doesNotThrowAnyException()
    }

    @Test
    fun `rejects blank customer ref`() {
        assertThatThrownBy { validator.validate(ReserveSeatsUseCaseReq(1, listOf(1), " ")) }
            .isInstanceOf(ValidationException::class.java)
            .hasMessage("customerRef is required")
    }

    @Test
    fun `rejects empty seat list`() {
        assertThatThrownBy { validator.validate(ReserveSeatsUseCaseReq(1, emptyList(), "alice")) }
            .isInstanceOf(ValidationException::class.java)
            .hasMessage("at least one seat is required")
    }

    @Test
    fun `rejects more than max seats`() {
        assertThatThrownBy { validator.validate(ReserveSeatsUseCaseReq(1, (1L..7L).toList(), "alice")) }
            .isInstanceOf(ValidationException::class.java)
            .hasMessage("at most 6 seats per order")
    }

    @Test
    fun `rejects duplicate seats`() {
        assertThatThrownBy { validator.validate(ReserveSeatsUseCaseReq(1, listOf(1, 1), "alice")) }
            .isInstanceOf(ValidationException::class.java)
            .hasMessage("duplicate seats in request")
    }
}
