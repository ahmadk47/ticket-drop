package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.common.PriceDto

interface EventPriceDao {
    fun findByEvent(eventId: Long): Map<String, PriceDto>
}
