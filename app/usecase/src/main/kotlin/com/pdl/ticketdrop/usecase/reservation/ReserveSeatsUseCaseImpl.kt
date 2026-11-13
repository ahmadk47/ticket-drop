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
import com.pdl.ticketdrop.usecase.lookup.Lookups
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.reservation.response.ReserveSeatsUseCaseRes
import com.pdl.ticketdrop.validation.ReserveSeatsValidator
import com.pdl.ticketdrop.validation.Validator
import com.pdl.ticketdrop.validation.rules.EventOnSaleRule
import java.math.BigDecimal
import java.time.Clock
import java.time.Duration
import java.time.Instant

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
        val now: Instant = clock.instant()

        val event: EventDto = Lookups.requireEvent(eventDao, request.eventId)
        eventOnSaleRule.validate(event)

        val seats: List<EventSeatDto> = eventSeatDao.findByIds(event.id, request.eventSeatIds)
        if (seats.size != request.eventSeatIds.size) {
            throw NotFoundException("Some seats do not belong to event ${event.id}")
        }

        val prices: Map<Long, PriceDto> = priceEachSeat(event.id, seats)
        val total: PriceDto = totalOf(prices.values)
        val items = ArrayList<OrderItemDto>()
        for (seat: EventSeatDto in seats) {
            items.add(OrderItemDto(seat.id, prices.getValue(seat.id).amount))
        }
        val orderId: Long = orderDao.create(NewOrderDto(event.id, request.customerRef, total, items), now)

        val hold = SeatHoldDto(orderId, request.customerRef, now.plus(holdTtl))
        val unavailable = ArrayList<Long>()
        for (seatId: Long in inDeadlockSafeOrder(request.eventSeatIds)) {
            val held: Boolean = eventSeatDao.tryHold(event.id, seatId, hold)
            if (!held) {
                unavailable.add(seatId)
            }
        }
        if (unavailable.isNotEmpty()) {
            throw SeatUnavailableException(unavailable)
        }

        return ReserveSeatsUseCaseRes(orderId, hold.expiresAt, total)
    }

    private fun priceEachSeat(eventId: Long, seats: List<EventSeatDto>): Map<Long, PriceDto> {
        val tierPrices: Map<String, PriceDto> = eventPriceDao.findByEvent(eventId)

        val prices = LinkedHashMap<Long, PriceDto>()
        for (seat: EventSeatDto in seats) {
            val price: PriceDto? = tierPrices[seat.priceTier]
            if (price == null) {
                throw ValidationException("No price for tier ${seat.priceTier} on event $eventId")
            }
            prices[seat.id] = price
        }
        return prices
    }

    private fun totalOf(prices: Collection<PriceDto>): PriceDto {
        val currency: String = prices.first().currency
        var sum: BigDecimal = BigDecimal.ZERO
        for (price: PriceDto in prices) {
            if (price.currency != currency) {
                throw ValidationException("Mixed currencies in one order")
            }
            sum = sum.add(price.amount)
        }
        return PriceDto(sum, currency)
    }

    private fun inDeadlockSafeOrder(eventSeatIds: List<Long>): List<Long> {
        return eventSeatIds.sorted()
    }
}
