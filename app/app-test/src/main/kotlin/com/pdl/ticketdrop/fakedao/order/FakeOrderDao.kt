package com.pdl.ticketdrop.fakedao.order

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.enums.OrderStatus
import java.time.Instant

class FakeOrderDao : OrderDao {
    private val orders = linkedMapOf<Long, OrderDto>()
    private var nextId = 1L

    val created: List<OrderDto> get() = orders.values.toList()

    override fun create(order: NewOrderDto, createdAt: Instant): Long {
        val id = nextId++
        orders[id] = OrderDto(
            id = id,
            eventId = order.eventId,
            customerRef = order.customerRef,
            status = OrderStatus.PENDING_PAYMENT,
            total = order.total,
            items = order.items,
            createdAt = createdAt,
        )
        return id
    }

    override fun findById(id: Long): OrderDto? = orders[id]
}
