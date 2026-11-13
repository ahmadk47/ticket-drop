package com.pdl.ticketdrop.formatter.order

import com.pdl.ticketdrop.controller.order.response.OrderResponse
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.dto.order.OrderItemDto
import org.springframework.stereotype.Component

@Component
class OrderResponseFormatter {

    fun format(order: OrderDto): OrderResponse {
        val seatIds = ArrayList<Long>()
        for (item: OrderItemDto in order.items) {
            seatIds.add(item.eventSeatId)
        }
        return OrderResponse(
            id = order.id,
            eventId = order.eventId,
            customerRef = order.customerRef,
            status = order.status.name,
            totalAmount = order.total.amount,
            currency = order.total.currency,
            seatIds = seatIds,
            createdAt = order.createdAt,
        )
    }
}
