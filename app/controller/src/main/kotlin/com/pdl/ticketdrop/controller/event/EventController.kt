package com.pdl.ticketdrop.controller.event

import com.pdl.ticketdrop.controller.event.request.ReserveSeatsRequest
import com.pdl.ticketdrop.controller.event.response.EventResponse
import com.pdl.ticketdrop.controller.event.response.ReservationResponse
import com.pdl.ticketdrop.controller.event.response.SeatResponse
import com.pdl.ticketdrop.formatter.event.EventResponseFormatter
import com.pdl.ticketdrop.formatter.event.ReservationResponseFormatter
import com.pdl.ticketdrop.formatter.event.ReserveSeatsRequestFormatter
import com.pdl.ticketdrop.formatter.event.SeatResponseFormatter
import com.pdl.ticketdrop.service.EventService
import com.pdl.ticketdrop.service.ReservationService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

@RestController
@RequestMapping("/events")
class EventController(
    private val eventService: EventService,
    private val reservationService: ReservationService,
    private val eventResponseFormatter: EventResponseFormatter,
    private val seatResponseFormatter: SeatResponseFormatter,
    private val reserveSeatsRequestFormatter: ReserveSeatsRequestFormatter,
    private val reservationResponseFormatter: ReservationResponseFormatter,
) {

    @GetMapping
    fun listEvents(): List<EventResponse> = eventService.listEvents().map(eventResponseFormatter::format)

    @GetMapping("/{eventId}")
    fun getEvent(@PathVariable eventId: Long): EventResponse =
        eventResponseFormatter.format(eventService.getEvent(eventId))

    @GetMapping("/{eventId}/seats")
    fun getSeats(@PathVariable eventId: Long): List<SeatResponse> =
        eventService.getSeats(eventId).map(seatResponseFormatter::format)

    @PostMapping("/{eventId}/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    fun reserveSeats(
        @PathVariable eventId: Long,
        @RequestBody request: ReserveSeatsRequest,
        principal: Principal,
    ): ReservationResponse {
        val res = reservationService.reserve(reserveSeatsRequestFormatter.format(eventId, request, principal.name))
        return reservationResponseFormatter.format(res)
    }
}
