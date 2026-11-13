package com.pdl.ticketdrop.fakedao.order

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.enums.OrderStatus
import java.time.Instant

class FakeOrderDao : OrderDao {
    private val orders = linkedMapOf<Long, OrderDto>()
    private var nextId = 1L

    val created: List<OrderDto>
        get() {
            return ArrayList(orders.values)
        }

    override fun create(order: NewOrderDto, createdAt: Instant): Long {
        val id: Long = nextId
        nextId = nextId + 1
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

    override fun findById(id: Long): OrderDto? {
        return orders[id]
    }

    override fun updateStatus(orderId: Long, from: OrderStatus, to: OrderStatus, paymentRef: String?, at: Instant): Boolean {
        val order: OrderDto? = orders[orderId]
        if (order == null || order.status != from) {
            return false
        }
        orders[orderId] = order.copy(status = to)
        return true
    }
}
