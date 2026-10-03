package com.pdl.ticketdrop.dao.hibernate.eventprice

import com.pdl.ticketdrop.dao.EventPriceDao
import com.pdl.ticketdrop.dao.hibernate.repository.EventPriceRepository
import com.pdl.ticketdrop.dto.common.PriceDto
import org.springframework.stereotype.Component

@Component
class EventPriceHibernateDao(
    private val eventPriceRepository: EventPriceRepository,
    private val eventPriceEntityMapper: EventPriceEntityMapper,
) : EventPriceDao {

    override fun findByEvent(eventId: Long): Map<String, PriceDto> =
        eventPriceRepository.findByEventId(eventId).associate { it.priceTier to eventPriceEntityMapper.toDto(it) }
}
