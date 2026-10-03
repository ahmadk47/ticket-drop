package com.pdl.ticketdrop.dao.hibernate.eventprice

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.entities.EventPriceEntity
import org.springframework.stereotype.Component

@Component
class EventPriceEntityMapper {

    fun toDto(entity: EventPriceEntity) = PriceDto(entity.amount, entity.currency)
}
