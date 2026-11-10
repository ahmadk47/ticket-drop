package com.pdl.ticketdrop.usecase.hold

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderItemDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.enums.SeatEventType
import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.fakedao.order.FakeOrderDao
import com.pdl.ticketdrop.fakedao.seat.FakeEventSeatDao
import com.pdl.ticketdrop.fakeport.payment.FakeSeatEventPort
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class ReleaseExpiredHoldsUseCaseImplTest {

    private val now = Instant.parse("2026-11-10T10:00:00Z")
    private val seatDao = FakeEventSeatDao(
        EventSeatDto(10, 1, "VIP", "A", 1, "VIP", SeatStatus.FREE),
        EventSeatDto(11, 1, "VIP", "A", 2, "VIP", SeatStatus.FREE),
        EventSeatDto(12, 1, "VIP", "A", 3, "VIP", SeatStatus.FREE),
    )
    private val orderDao = FakeOrderDao()
    private val events = FakeSeatEventPort()
    private val useCase = ReleaseExpiredHoldsUseCaseImpl(orderDao, seatDao, events, Clock.fixed(now, ZoneOffset.UTC))

    private fun order(seatId: Long, expiresAt: Instant): Long {
        val id = orderDao.create(NewOrderDto(1, "alice", PriceDto(BigDecimal.TEN, "JOD"), listOf(OrderItemDto(seatId, BigDecimal.TEN))), now)
        seatDao.tryHold(1, seatId, SeatHoldDto(id, "alice", expiresAt))
        return id
    }

    @Test
    fun `expires orders whose hold ran out and frees their seats`() {
        val expired = order(10, now.minusSeconds(1))
        val active = order(11, now.plusSeconds(60))

        val res = useCase.execute()

        assertThat(res.expiredOrderIds).containsExactly(expired)
        assertThat(orderDao.findById(expired)!!.status).isEqualTo(OrderStatus.EXPIRED)
        assertThat(seatDao.statusOf(10)).isEqualTo(SeatStatus.FREE)
        assertThat(orderDao.findById(active)!!.status).isEqualTo(OrderStatus.PENDING_PAYMENT)
        assertThat(seatDao.statusOf(11)).isEqualTo(SeatStatus.HELD)
        assertThat(events.events.single().type).isEqualTo(SeatEventType.RELEASED)
    }

    @Test
    fun `leaves an order alone if it was paid in the meantime`() {
        val paid = order(12, now.minusSeconds(1))
        orderDao.updateStatus(paid, OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, "pay", now)

        assertThat(useCase.execute().expiredOrderIds).isEmpty()
        assertThat(seatDao.statusOf(12)).isEqualTo(SeatStatus.HELD)
    }
}
