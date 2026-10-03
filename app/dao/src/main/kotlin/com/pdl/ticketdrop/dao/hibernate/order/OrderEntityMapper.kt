package com.pdl.ticketdrop.dao.hibernate.order

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.dto.order.OrderItemDto
import com.pdl.ticketdrop.entities.CustomerOrderEntity
import com.pdl.ticketdrop.entities.OrderItemEntity
import com.pdl.ticketdrop.enums.OrderStatus
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class OrderEntityMapper {

    fun toEntity(order: NewOrderDto, createdAt: Instant) = CustomerOrderEntity(
        eventId = order.eventId,
        customerRef = order.customerRef,
        status = OrderStatus.PENDING_PAYMENT.name,
        totalAmount = order.total.amount,
        currency = order.total.currency,
        createdAt = createdAt,
        updatedAt = createdAt,
        items = order.items.map { OrderItemEntity(eventSeatId = it.eventSeatId, price = it.price) }.toMutableList(),
    )

    fun toDto(entity: CustomerOrderEntity) = OrderDto(
        id = entity.id!!,
        eventId = entity.eventId,
        customerRef = entity.customerRef,
        status = OrderStatus.valueOf(entity.status),
        total = PriceDto(entity.totalAmount, entity.currency),
        items = entity.items.map { OrderItemDto(it.eventSeatId, it.price) },
        createdAt = entity.createdAt,
    )
}
