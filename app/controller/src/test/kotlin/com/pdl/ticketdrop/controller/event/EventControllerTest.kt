package com.pdl.ticketdrop.controller.event

import com.pdl.ticketdrop.controller.standaloneMockMvc
import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.enums.EventStatus
import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.exception.SaleNotOpenException
import com.pdl.ticketdrop.exception.SeatUnavailableException
import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.formatter.event.EventResponseFormatter
import com.pdl.ticketdrop.formatter.event.ReservationResponseFormatter
import com.pdl.ticketdrop.formatter.event.ReserveSeatsRequestFormatter
import com.pdl.ticketdrop.formatter.event.SeatResponseFormatter
import com.pdl.ticketdrop.service.EventService
import com.pdl.ticketdrop.service.ReservationService
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.reservation.response.ReserveSeatsUseCaseRes
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.math.BigDecimal
import java.security.Principal
import java.time.Instant

class EventControllerTest {

    private val eventService = mockk<EventService>()
    private val reservationService = mockk<ReservationService>()
    private val mockMvc = standaloneMockMvc(
        EventController(
            eventService,
            reservationService,
            EventResponseFormatter(),
            SeatResponseFormatter(),
            ReserveSeatsRequestFormatter(),
            ReservationResponseFormatter(),
        ),
    )

    private val t = Instant.parse("2026-11-01T10:00:00Z")
    private val alice = Principal { "alice" }

    @Test
    fun `lists events`() {
        every { eventService.listEvents() } returns listOf(EventDto(1, 1, "Launch Night", t, t, EventStatus.ON_SALE))

        mockMvc.get("/events").andExpect {
            status { isOk() }
            jsonPath("$[0].id") { value(1) }
            jsonPath("$[0].name") { value("Launch Night") }
            jsonPath("$[0].status") { value("ON_SALE") }
            jsonPath("$[0].startsAt") { value("2026-11-01T10:00:00Z") }
        }
    }

    @Test
    fun `returns 404 for unknown event`() {
        every { eventService.getEvent(9) } throws NotFoundException("Event 9 not found")

        mockMvc.get("/events/9").andExpect {
            status { isNotFound() }
            jsonPath("$.detail") { value("Event 9 not found") }
        }
    }

    @Test
    fun `lists seats`() {
        every { eventService.getSeats(1) } returns listOf(EventSeatDto(7, 1, "VIP", "A", 3, "VIP", SeatStatus.HELD))

        mockMvc.get("/events/1/seats").andExpect {
            status { isOk() }
            jsonPath("$[0].id") { value(7) }
            jsonPath("$[0].section") { value("VIP") }
            jsonPath("$[0].row") { value("A") }
            jsonPath("$[0].number") { value(3) }
            jsonPath("$[0].priceTier") { value("VIP") }
            jsonPath("$[0].status") { value("HELD") }
        }
    }

    @Test
    fun `reserves seats with 201`() {
        every { reservationService.reserve(ReserveSeatsUseCaseReq(1, listOf(7, 8), "alice")) } returns
            ReserveSeatsUseCaseRes(42, t, PriceDto(BigDecimal("300.00"), "JOD"))

        mockMvc.post("/events/1/reservations") {
            principal = alice
            contentType = MediaType.APPLICATION_JSON
            content = """{"seatIds":[7,8]}"""
        }.andExpect {
            status { isCreated() }
            jsonPath("$.orderId") { value(42) }
            jsonPath("$.totalAmount") { value(300.00) }
            jsonPath("$.currency") { value("JOD") }
            jsonPath("$.expiresAt") { value("2026-11-01T10:00:00Z") }
        }
    }

    @Test
    fun `maps seat conflict to 409 with seat ids`() {
        every { reservationService.reserve(any()) } throws SeatUnavailableException(listOf(8))

        mockMvc.post("/events/1/reservations") {
            principal = alice
            contentType = MediaType.APPLICATION_JSON
            content = """{"seatIds":[7,8]}"""
        }.andExpect {
            status { isConflict() }
            jsonPath("$.seatIds[0]") { value(8) }
        }
    }

    @Test
    fun `maps closed sale to 409 and validation to 400`() {
        every { reservationService.reserve(ReserveSeatsUseCaseReq(2, listOf(1), "alice")) } throws SaleNotOpenException(2)
        every { reservationService.reserve(ReserveSeatsUseCaseReq(1, emptyList(), "alice")) } throws
            ValidationException("at least one seat is required")

        mockMvc.post("/events/2/reservations") {
            principal = alice
            contentType = MediaType.APPLICATION_JSON
            content = """{"seatIds":[1]}"""
        }.andExpect { status { isConflict() } }

        mockMvc.post("/events/1/reservations") {
            principal = alice
            contentType = MediaType.APPLICATION_JSON
            content = """{}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.detail") { value("at least one seat is required") }
        }
    }
}
