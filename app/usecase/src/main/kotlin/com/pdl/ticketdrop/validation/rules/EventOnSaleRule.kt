package com.pdl.ticketdrop.validation.rules

import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.enums.EventStatus
import com.pdl.ticketdrop.exception.SaleNotOpenException
import com.pdl.ticketdrop.validation.Validator
import java.time.Clock

class EventOnSaleRule(private val clock: Clock) : Validator<EventDto> {
    override fun validate(target: EventDto) {
        val opened: Boolean = !clock.instant().isBefore(target.saleOpensAt)
        if (target.status != EventStatus.ON_SALE || !opened) {
            throw SaleNotOpenException(target.id)
        }
    }
}
