package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatEventDto
import com.pdl.ticketdrop.dto.ticket.ETicketDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.enums.SeatEventType
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.port.SeatEventPort
import com.pdl.ticketdrop.port.TicketExportPort
import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.ConfirmPurchaseUseCaseRes
import com.pdl.ticketdrop.usecase.ticket.TicketCodeGenerator
import java.time.Clock
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor

class ConfirmPurchaseUseCaseImpl(
    private val orderDao: OrderDao,
    private val eventSeatDao: EventSeatDao,
    private val seatEventPort: SeatEventPort,
    private val ticketExportPort: TicketExportPort,
    private val ticketExecutor: Executor,
    private val clock: Clock,
) : ConfirmPurchaseUseCase {

    override fun execute(request: ConfirmPurchaseUseCaseReq): ConfirmPurchaseUseCaseRes {
        val now = clock.instant()
        val order = orderDao.findById(request.orderId) ?: throw NotFoundException("Order ${request.orderId} not found")
        if (!orderDao.updateStatus(order.id, OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, request.paymentRef, now)) {
            return ConfirmPurchaseUseCaseRes(applied = false, ticketCount = 0)
        }

        eventSeatDao.markSoldForOrder(order.id)
        val seats = eventSeatDao.findByIds(order.eventId, order.items.map { it.eventSeatId })
        val tickets = generateInParallel(order, seats, request.paymentRef)
        ticketExportPort.export(tickets)
        seatEventPort.publish(SeatEventDto(order.eventId, seats.map { it.id }, SeatEventType.SOLD, now))
        return ConfirmPurchaseUseCaseRes(applied = true, ticketCount = tickets.size)
    }

    /** One task per seat on the ticket pool; join keeps the order of the seats. */
    private fun generateInParallel(order: OrderDto, seats: List<EventSeatDto>, paymentRef: String): List<ETicketDto> =
        seats.map { seat -> CompletableFuture.supplyAsync({ ticketFor(order, seat, paymentRef) }, ticketExecutor) }
            .map { it.join() }

    private fun ticketFor(order: OrderDto, seat: EventSeatDto, paymentRef: String) = ETicketDto(
        code = TicketCodeGenerator.codeFor(order.id, seat.id, paymentRef),
        orderId = order.id,
        eventId = order.eventId,
        eventSeatId = seat.id,
        section = seat.section,
        rowLabel = seat.rowLabel,
        seatNumber = seat.seatNumber,
        customerRef = order.customerRef,
    )
}
