package com.pdl.ticketdrop.fakedao.eventprice

import com.pdl.ticketdrop.dao.EventPriceDao
import com.pdl.ticketdrop.dto.common.PriceDto

class FakeEventPriceDao(private val prices: Map<Long, Map<String, PriceDto>>) : EventPriceDao {
    override fun findByEvent(eventId: Long): Map<String, PriceDto> {
        val eventPrices: Map<String, PriceDto>? = prices[eventId]
        if (eventPrices == null) {
            return emptyMap()
        }
        return eventPrices
    }
}
