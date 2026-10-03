package com.pdl.ticketdrop.validation.rules

import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.enums.EventStatus
import com.pdl.ticketdrop.exception.SaleNotOpenException
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class EventOnSaleRuleTest {

    private val opensAt = Instant.parse("2026-11-01T10:00:00Z")
    private fun event(status: EventStatus) =
        EventDto(1, 1, "Launch Night", Instant.parse("2026-12-01T20:00:00Z"), opensAt, status)
    private fun ruleAt(now: Instant) = EventOnSaleRule(Clock.fixed(now, ZoneOffset.UTC))

    @Test
    fun `passes when status is ON_SALE and sale has opened`() {
        assertThatCode { ruleAt(opensAt).validate(event(EventStatus.ON_SALE)) }.doesNotThrowAnyException()
    }

    @Test
    fun `fails before sale opens`() {
        assertThatThrownBy { ruleAt(opensAt.minusSeconds(1)).validate(event(EventStatus.ON_SALE)) }
            .isInstanceOf(SaleNotOpenException::class.java)
    }

    @Test
    fun `fails when status is not ON_SALE`() {
        assertThatThrownBy { ruleAt(opensAt.plusSeconds(60)).validate(event(EventStatus.DRAFT)) }
            .isInstanceOf(SaleNotOpenException::class.java)
    }
}
