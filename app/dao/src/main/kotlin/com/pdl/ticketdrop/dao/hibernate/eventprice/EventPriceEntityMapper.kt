package com.pdl.ticketdrop.dao.hibernate.eventprice

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.entities.TD_EventPrice
import org.springframework.stereotype.Component

@Component
class EventPriceEntityMapper {

    fun toDto(entity: TD_EventPrice): PriceDto {
        return PriceDto(entity.amount, entity.currency)
    }
}
