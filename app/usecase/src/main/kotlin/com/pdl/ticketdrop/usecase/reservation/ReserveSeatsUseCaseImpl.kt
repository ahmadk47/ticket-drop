package com.pdl.ticketdrop.usecase.reservation

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dao.EventPriceDao
import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderItemDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.exception.SeatUnavailableException
import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.reservation.response.ReserveSeatsUseCaseRes
import com.pdl.ticketdrop.validation.ReserveSeatsValidator
import com.pdl.ticketdrop.validation.Validator
import com.pdl.ticketdrop.validation.rules.EventOnSaleRule
import java.time.Clock
import java.time.Duration

class ReserveSeatsUseCaseImpl(
    private val eventDao: EventDao,
    private val eventSeatDao: EventSeatDao,
    private val eventPriceDao: EventPriceDao,
    private val orderDao: OrderDao,
    private val clock: Clock,
    private val holdTtl: Duration,
    private val requestValidator: Validator<ReserveSeatsUseCaseReq> = ReserveSeatsValidator(),
    private val eventOnSaleRule: Validator<EventDto> = EventOnSaleRule(clock),
) : ReserveSeatsUseCase {

    override fun execute(request: ReserveSeatsUseCaseReq): ReserveSeatsUseCaseRes {
        requestValidator.validate(request)
        val now = clock.instant()

        val event = eventDao.findById(request.eventId)
            ?: throw NotFoundException("Event ${request.eventId} not found")
        eventOnSaleRule.validate(event)

        val seats = eventSeatDao.findByIds(event.id, request.eventSeatIds)
        if (seats.size != request.eventSeatIds.size) {
            throw NotFoundException("Some seats do not belong to event ${event.id}")
        }

        val prices = seatPrices(event.id, seats)
        val total = totalOf(prices.values.toList())
        val items = seats.map { OrderItemDto(it.id, prices.getValue(it.id).amount) }
        val orderId = orderDao.create(NewOrderDto(event.id, request.customerRef, total, items), now)

        // Ascending id order keeps concurrent multi-seat holds from deadlocking in the DB.
        val hold = SeatHoldDto(orderId, request.customerRef, now.plus(holdTtl))
        val unavailable = request.eventSeatIds.sorted().filterNot { eventSeatDao.tryHold(event.id, it, hold) }
        if (unavailable.isNotEmpty()) throw SeatUnavailableException(unavailable)

        return ReserveSeatsUseCaseRes(orderId, hold.expiresAt, total)
    }

    private fun seatPrices(eventId: Long, seats: List<EventSeatDto>): Map<Long, PriceDto> {
        val tierPrices = eventPriceDao.findByEvent(eventId)
        return seats.associate { seat ->
            seat.id to (tierPrices[seat.priceTier]
                ?: throw ValidationException("No price for tier ${seat.priceTier} on event $eventId"))
        }
    }

    private fun totalOf(prices: List<PriceDto>): PriceDto {
        val currency = prices.first().currency
        if (prices.any { it.currency != currency }) throw ValidationException("Mixed currencies in one order")
        return PriceDto(prices.sumOf { it.amount }, currency)
    }
}
