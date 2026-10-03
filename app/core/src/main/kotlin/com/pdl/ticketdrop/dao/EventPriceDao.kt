package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.common.PriceDto

interface EventPriceDao {
    /** Prices keyed by price tier. */
    fun findByEvent(eventId: Long): Map<String, PriceDto>
}
