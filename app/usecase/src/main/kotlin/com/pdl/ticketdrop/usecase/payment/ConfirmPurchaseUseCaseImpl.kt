package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.dto.order.OrderItemDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.ticket.ETicketDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.port.TicketExportPort
import com.pdl.ticketdrop.usecase.lookup.Lookups
import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.ConfirmPurchaseUseCaseRes
import com.pdl.ticketdrop.usecase.ticket.TicketCodeGenerator
import java.time.Clock
import java.time.Instant
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor

class ConfirmPurchaseUseCaseImpl(
    private val orderDao: OrderDao,
    private val eventSeatDao: EventSeatDao,
    private val ticketExportPort: TicketExportPort,
    private val ticketExecutor: Executor,
    private val clock: Clock,
) : ConfirmPurchaseUseCase {

    override fun execute(request: ConfirmPurchaseUseCaseReq): ConfirmPurchaseUseCaseRes {
        val now: Instant = clock.instant()
        val order: OrderDto = Lookups.requireOrder(orderDao, request.orderId)

        val changed: Boolean = orderDao.updateStatus(order.id, OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, request.paymentRef, now)
        if (!changed) {
            return ConfirmPurchaseUseCaseRes(false, 0)
        }

        eventSeatDao.markSoldForOrder(order.id)

        val seatIds = ArrayList<Long>()
        for (item: OrderItemDto in order.items) {
            seatIds.add(item.eventSeatId)
        }
        val seats: List<EventSeatDto> = eventSeatDao.findByIds(order.eventId, seatIds)

        val tickets: List<ETicketDto> = generateInParallel(order, seats, request.paymentRef)
        ticketExportPort.export(tickets)
        return ConfirmPurchaseUseCaseRes(true, tickets.size)
    }

    private fun generateInParallel(order: OrderDto, seats: List<EventSeatDto>, paymentRef: String): List<ETicketDto> {
        val futures = ArrayList<CompletableFuture<ETicketDto>>()
        for (seat: EventSeatDto in seats) {
            val future: CompletableFuture<ETicketDto> =
                CompletableFuture.supplyAsync({ ticketFor(order, seat, paymentRef) }, ticketExecutor)
            futures.add(future)
        }

        val tickets = ArrayList<ETicketDto>()
        for (future: CompletableFuture<ETicketDto> in futures) {
            tickets.add(future.join())
        }
        return tickets
    }

    private fun ticketFor(order: OrderDto, seat: EventSeatDto, paymentRef: String): ETicketDto {
        val code: String = TicketCodeGenerator.codeFor(order.id, seat.id, paymentRef)
        return ETicketDto(
            code = code,
            orderId = order.id,
            eventId = order.eventId,
            eventSeatId = seat.id,
            section = seat.section,
            rowLabel = seat.rowLabel,
            seatNumber = seat.seatNumber,
            customerRef = order.customerRef,
        )
    }
}
