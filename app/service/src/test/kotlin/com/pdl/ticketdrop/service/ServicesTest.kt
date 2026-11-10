package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.enums.EventStatus
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.fakedao.event.FakeEventDao
import com.pdl.ticketdrop.fakedao.eventprice.FakeEventPriceDao
import com.pdl.ticketdrop.fakedao.order.FakeOrderDao
import com.pdl.ticketdrop.fakedao.seat.FakeEventSeatDao
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCaseImpl
import com.pdl.ticketdrop.usecase.event.GetEventUseCaseImpl
import com.pdl.ticketdrop.usecase.event.ListEventsUseCaseImpl
import com.pdl.ticketdrop.usecase.order.GetOrderUseCaseImpl
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCaseImpl
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class ServicesTest {

    private val now = Instant.parse("2026-11-01T10:00:00Z")
    private val eventDao = FakeEventDao(EventDto(1, 1, "Launch Night", now, now, EventStatus.ON_SALE))
    private val seatDao = FakeEventSeatDao(EventSeatDto(1, 1, "VIP", "A", 1, "VIP", SeatStatus.FREE))
    private val orderDao = FakeOrderDao()
    private val getEvent = GetEventUseCaseImpl(eventDao)

    private val eventService = EventServiceImpl(
        ListEventsUseCaseImpl(eventDao), getEvent, GetEventSeatsUseCaseImpl(getEvent, seatDao),
    )
    private val reservationService = ReservationServiceImpl(
        ReserveSeatsUseCaseImpl(
            eventDao, seatDao,
            FakeEventPriceDao(mapOf(1L to mapOf("VIP" to PriceDto(BigDecimal("150.00"), "JOD")))),
            orderDao, Clock.fixed(now, ZoneOffset.UTC), Duration.ofMinutes(5),
        ),
    )
    private val orderService = OrderServiceImpl(GetOrderUseCaseImpl(orderDao))

    @Test
    fun `event service exposes events and seats`() {
        assertThat(eventService.listEvents()).hasSize(1)
        assertThat(eventService.getEvent(1).name).isEqualTo("Launch Night")
        assertThat(eventService.getSeats(1)).hasSize(1)
    }

    @Test
    fun `reservation then order lookup`() {
        val res = reservationService.reserve(ReserveSeatsUseCaseReq(1, listOf(1), "alice"))

        assertThat(orderService.getOrder(res.orderId, "alice").status).isEqualTo(OrderStatus.PENDING_PAYMENT)
    }
}
