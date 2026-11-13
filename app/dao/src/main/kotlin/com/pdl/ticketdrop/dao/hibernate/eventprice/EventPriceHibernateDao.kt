package com.pdl.ticketdrop.dao.hibernate.eventprice

import com.pdl.ticketdrop.dao.EventPriceDao
import com.pdl.ticketdrop.dao.hibernate.repository.EventPriceRepository
import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.entities.TD_EventPrice
import org.springframework.stereotype.Component

@Component
class EventPriceHibernateDao(
    private val eventPriceRepository: EventPriceRepository,
    private val eventPriceEntityMapper: EventPriceEntityMapper,
) : EventPriceDao {

    override fun findByEvent(eventId: Long): Map<String, PriceDto> {
        val prices = HashMap<String, PriceDto>()
        for (entity: TD_EventPrice in eventPriceRepository.findByEventId(eventId)) {
            prices[entity.priceTier] = eventPriceEntityMapper.toDto(entity)
        }
        return prices
    }
}
