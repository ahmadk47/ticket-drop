package com.pdl.ticketdrop.usecase.lookup

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.exception.NotFoundException

object Lookups {

    fun requireEvent(eventDao: EventDao, eventId: Long): EventDto {
        val event: EventDto? = eventDao.findById(eventId)
        if (event == null) {
            throw NotFoundException("Event $eventId not found")
        }
        return event
    }

    fun requireOrder(orderDao: OrderDao, orderId: Long): OrderDto {
        val order: OrderDto? = orderDao.findById(orderId)
        if (order == null) {
            throw NotFoundException("Order $orderId not found")
        }
        return order
    }
}
