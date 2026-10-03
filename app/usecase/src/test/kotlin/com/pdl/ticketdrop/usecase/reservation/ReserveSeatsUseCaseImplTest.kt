package com.pdl.ticketdrop.usecase.reservation

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.enums.EventStatus
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.exception.SaleNotOpenException
import com.pdl.ticketdrop.exception.SeatUnavailableException
import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.fakedao.event.FakeEventDao
import com.pdl.ticketdrop.fakedao.eventprice.FakeEventPriceDao
import com.pdl.ticketdrop.fakedao.order.FakeOrderDao
import com.pdl.ticketdrop.fakedao.seat.FakeEventSeatDao
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class ReserveSeatsUseCaseImplTest {

    private val now = Instant.parse("2026-11-01T10:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val onSale = EventDto(1, 1, "Launch Night", now.plusSeconds(86_400), now.minusSeconds(60), EventStatus.ON_SALE)
    private val draft = EventDto(2, 1, "Later", now.plusSeconds(86_400), now.minusSeconds(60), EventStatus.DRAFT)

    private val seatDao = FakeEventSeatDao(
        EventSeatDto(10, 1, "VIP", "A", 1, "VIP", SeatStatus.FREE),
        EventSeatDto(11, 1, "Floor", "B", 1, "STANDARD", SeatStatus.FREE),
        EventSeatDto(12, 1, "Floor", "B", 2, "STANDARD", SeatStatus.SOLD),
    )
    private val priceDao = FakeEventPriceDao(
        mapOf(1L to mapOf("VIP" to PriceDto(BigDecimal("150.00"), "JOD"), "STANDARD" to PriceDto(BigDecimal("50.00"), "JOD"))),
    )
    private val orderDao = FakeOrderDao()
    private val useCase = ReserveSeatsUseCaseImpl(
        FakeEventDao(onSale, draft), seatDao, priceDao, orderDao, clock, Duration.ofMinutes(5),
    )

    @Test
    fun `holds free seats and creates a pending order priced by tier`() {
        val res = useCase.execute(ReserveSeatsUseCaseReq(1, listOf(11, 10), "alice"))

        assertThat(res.expiresAt).isEqualTo(now.plus(Duration.ofMinutes(5)))
        assertThat(res.total.amount).isEqualByComparingTo("200.00")
        assertThat(res.total.currency).isEqualTo("JOD")

        val order = orderDao.findById(res.orderId)!!
        assertThat(order.status).isEqualTo(OrderStatus.PENDING_PAYMENT)
        assertThat(order.customerRef).isEqualTo("alice")
        assertThat(order.items.map { it.eventSeatId }).containsExactlyInAnyOrder(10L, 11L)

        assertThat(seatDao.statusOf(10)).isEqualTo(SeatStatus.HELD)
        assertThat(seatDao.statusOf(11)).isEqualTo(SeatStatus.HELD)
        assertThat(seatDao.holdOf(10)!!.orderId).isEqualTo(res.orderId)
    }

    @Test
    fun `fails with every unavailable seat`() {
        assertThatThrownBy { useCase.execute(ReserveSeatsUseCaseReq(1, listOf(10, 12), "alice")) }
            .isInstanceOfSatisfying(SeatUnavailableException::class.java) {
                assertThat(it.eventSeatIds).containsExactly(12L)
            }
    }

    @Test
    fun `second customer cannot hold an already held seat`() {
        useCase.execute(ReserveSeatsUseCaseReq(1, listOf(10), "alice"))

        assertThatThrownBy { useCase.execute(ReserveSeatsUseCaseReq(1, listOf(10), "bob")) }
            .isInstanceOf(SeatUnavailableException::class.java)
    }

    @Test
    fun `fails when event does not exist`() {
        assertThatThrownBy { useCase.execute(ReserveSeatsUseCaseReq(99, listOf(10), "alice")) }
            .isInstanceOf(NotFoundException::class.java)
    }

    @Test
    fun `fails when sale is not open`() {
        assertThatThrownBy { useCase.execute(ReserveSeatsUseCaseReq(2, listOf(10), "alice")) }
            .isInstanceOf(SaleNotOpenException::class.java)
    }

    @Test
    fun `fails when a seat does not belong to the event`() {
        assertThatThrownBy { useCase.execute(ReserveSeatsUseCaseReq(1, listOf(10, 999), "alice")) }
            .isInstanceOf(NotFoundException::class.java)
        assertThat(orderDao.created).isEmpty()
    }

    @Test
    fun `validates the request before touching storage`() {
        assertThatThrownBy { useCase.execute(ReserveSeatsUseCaseReq(1, emptyList(), "alice")) }
            .isInstanceOf(ValidationException::class.java)
        assertThat(orderDao.created).isEmpty()
    }
}
