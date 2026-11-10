package com.pdl.ticketdrop.dao.hibernate.seat

import com.pdl.ticketdrop.dao.hibernate.HibernateDaoTest
import com.pdl.ticketdrop.dao.hibernate.order.OrderHibernateDao
import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderItemDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.enums.SeatStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.math.BigDecimal
import java.time.Instant

class EventSeatHibernateDaoTest(
    @Autowired private val seatDao: EventSeatHibernateDao,
    @Autowired private val orderDao: OrderHibernateDao,
) : HibernateDaoTest() {

    @Test
    fun `reads seats with section and tier`() {
        val seats = seatDao.findByEvent(1)

        assertThat(seats).hasSize(400)
        val first = seats.first()
        assertThat(first.id).isEqualTo(1L)
        assertThat(first.section).isEqualTo("VIP")
        assertThat(first.priceTier).isEqualTo("VIP")
        assertThat(first.rowLabel).isEqualTo("A")
        assertThat(first.seatNumber).isEqualTo(1)
        assertThat(first.status).isEqualTo(SeatStatus.FREE)
        assertThat(seatDao.findByIds(1, listOf(1, 201, 9999)).map { it.priceTier }).containsExactly("VIP", "STANDARD")
    }

    @Test
    fun `holds a free seat only once`() {
        val now = Instant.parse("2026-11-01T10:00:00Z")
        val orderId = orderDao.create(
            NewOrderDto(1, "alice", PriceDto(BigDecimal("150.00"), "JOD"), listOf(OrderItemDto(5, BigDecimal("150.00")))),
            now,
        )
        val hold = SeatHoldDto(orderId, "alice", now.plusSeconds(300))

        assertThat(seatDao.tryHold(1, 5, hold)).isTrue()
        assertThat(seatDao.tryHold(1, 5, hold)).isFalse()
        assertThat(seatDao.tryHold(2, 6, hold)).isFalse()
        assertThat(seatDao.findByIds(1, listOf(5)).single().status).isEqualTo(SeatStatus.HELD)
    }

    @Test
    fun `sells and releases only the seats held by an order`() {
        val now = Instant.parse("2026-11-01T10:00:00Z")
        fun order() = orderDao.create(NewOrderDto(1, "alice", PriceDto(BigDecimal.TEN, "JOD"), emptyList()), now)
        val paid = order()
        val failed = order()
        seatDao.tryHold(1, 60, SeatHoldDto(paid, "alice", now.plusSeconds(300)))
        seatDao.tryHold(1, 61, SeatHoldDto(failed, "alice", now.plusSeconds(300)))

        assertThat(seatDao.markSoldForOrder(paid)).isEqualTo(1)
        assertThat(seatDao.releaseForOrder(failed)).isEqualTo(1)
        assertThat(seatDao.releaseForOrder(paid)).isEqualTo(0)

        val seats = seatDao.findByIds(1, listOf(60, 61)).associateBy { it.id }
        assertThat(seats.getValue(60).status).isEqualTo(SeatStatus.SOLD)
        assertThat(seats.getValue(61).status).isEqualTo(SeatStatus.FREE)
    }
}
