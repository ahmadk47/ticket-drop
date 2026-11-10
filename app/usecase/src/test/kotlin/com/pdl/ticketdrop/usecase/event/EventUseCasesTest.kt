package com.pdl.ticketdrop.usecase.event

import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.enums.EventStatus
import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.fakedao.event.FakeEventDao
import com.pdl.ticketdrop.fakedao.order.FakeOrderDao
import com.pdl.ticketdrop.fakedao.seat.FakeEventSeatDao
import com.pdl.ticketdrop.usecase.event.request.GetEventSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.event.request.GetEventUseCaseReq
import com.pdl.ticketdrop.usecase.order.GetOrderUseCaseImpl
import com.pdl.ticketdrop.usecase.order.request.GetOrderUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Instant

class EventUseCasesTest {

    private val t = Instant.parse("2026-11-01T10:00:00Z")
    private val early = EventDto(1, 1, "Early", t, t, EventStatus.ON_SALE)
    private val late = EventDto(2, 1, "Late", t.plusSeconds(3600), t, EventStatus.DRAFT)
    private val eventDao = FakeEventDao(late, early)
    private val seatDao = FakeEventSeatDao(
        EventSeatDto(1, 1, "VIP", "A", 1, "VIP", SeatStatus.FREE),
        EventSeatDto(2, 2, "VIP", "A", 1, "VIP", SeatStatus.FREE),
    )
    private val getEvent = GetEventUseCaseImpl(eventDao)

    @Test
    fun `lists events ordered by start time`() {
        assertThat(ListEventsUseCaseImpl(eventDao).execute().events.map { it.name }).containsExactly("Early", "Late")
    }

    @Test
    fun `gets an event or fails with not found`() {
        assertThat(getEvent.execute(GetEventUseCaseReq(1)).event).isEqualTo(early)
        assertThatThrownBy { getEvent.execute(GetEventUseCaseReq(99)) }.isInstanceOf(NotFoundException::class.java)
    }

    @Test
    fun `lists seats of an existing event only`() {
        val useCase = GetEventSeatsUseCaseImpl(getEvent, seatDao)

        assertThat(useCase.execute(GetEventSeatsUseCaseReq(1)).seats.map { it.id }).containsExactly(1L)
        assertThatThrownBy { useCase.execute(GetEventSeatsUseCaseReq(99)) }.isInstanceOf(NotFoundException::class.java)
    }

    @Test
    fun `get order fails with not found for unknown id`() {
        assertThatThrownBy { GetOrderUseCaseImpl(FakeOrderDao()).execute(GetOrderUseCaseReq(5, "alice")) }
            .isInstanceOf(NotFoundException::class.java)
            .hasMessage("Order 5 not found")
    }
}
