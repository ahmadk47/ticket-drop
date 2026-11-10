package com.pdl.ticketdrop.dao.hibernate.order

import com.pdl.ticketdrop.dao.hibernate.HibernateDaoTest
import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderItemDto
import com.pdl.ticketdrop.enums.OrderStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.math.BigDecimal
import java.time.Instant

class OrderHibernateDaoTest(@Autowired private val orderDao: OrderHibernateDao) : HibernateDaoTest() {

    @Test
    fun `creates and reads an order with items`() {
        val now = Instant.parse("2026-11-01T10:00:00Z")
        val orderId = orderDao.create(
            NewOrderDto(1, "alice", PriceDto(BigDecimal("150.00"), "JOD"), listOf(OrderItemDto(7, BigDecimal("150.00")))),
            now,
        )

        val order = orderDao.findById(orderId)!!
        assertThat(order.status).isEqualTo(OrderStatus.PENDING_PAYMENT)
        assertThat(order.total.amount).isEqualByComparingTo("150.00")
        assertThat(order.items.map { it.eventSeatId }).containsExactly(7L)
        assertThat(order.createdAt).isEqualTo(now)
        assertThat(orderDao.findById(999_999)).isNull()
    }

    @Test
    fun `updates status only from the expected state`() {
        val now = Instant.parse("2026-11-01T10:00:00Z")
        val id = orderDao.create(NewOrderDto(1, "alice", PriceDto(BigDecimal.TEN, "JOD"), emptyList()), now)

        assertThat(orderDao.updateStatus(id, OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, "pay-1", now)).isTrue()
        assertThat(orderDao.updateStatus(id, OrderStatus.PENDING_PAYMENT, OrderStatus.FAILED, null, now)).isFalse()
        assertThat(orderDao.findById(id)!!.status).isEqualTo(OrderStatus.PAID)
    }
}
