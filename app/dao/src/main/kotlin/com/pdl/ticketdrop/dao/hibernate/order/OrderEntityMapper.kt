package com.pdl.ticketdrop.dao.hibernate.order

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.dto.order.OrderItemDto
import com.pdl.ticketdrop.entities.TD_CustomerOrder
import com.pdl.ticketdrop.entities.TD_OrderItem
import com.pdl.ticketdrop.enums.OrderStatus
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class OrderEntityMapper {

    fun toEntity(order: NewOrderDto, createdAt: Instant): TD_CustomerOrder {
        val items = ArrayList<TD_OrderItem>()
        for (item: OrderItemDto in order.items) {
            items.add(TD_OrderItem(eventSeatId = item.eventSeatId, price = item.price))
        }
        return TD_CustomerOrder(
            eventId = order.eventId,
            customerRef = order.customerRef,
            status = OrderStatus.PENDING_PAYMENT.name,
            totalAmount = order.total.amount,
            currency = order.total.currency,
            createdAt = createdAt,
            updatedAt = createdAt,
            items = items,
        )
    }

    fun toDto(entity: TD_CustomerOrder): OrderDto {
        val items = ArrayList<OrderItemDto>()
        for (item: TD_OrderItem in entity.items) {
            items.add(OrderItemDto(item.eventSeatId, item.price))
        }
        return OrderDto(
            id = entity.id!!,
            eventId = entity.eventId,
            customerRef = entity.customerRef,
            status = OrderStatus.valueOf(entity.status),
            total = PriceDto(entity.totalAmount, entity.currency),
            items = items,
            createdAt = entity.createdAt,
        )
    }
}
