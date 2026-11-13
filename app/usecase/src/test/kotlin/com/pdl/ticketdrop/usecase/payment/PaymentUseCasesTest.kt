package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderItemDto
import com.pdl.ticketdrop.dto.seat.EventSeatDto
import com.pdl.ticketdrop.dto.seat.SeatHoldDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.exception.InvalidOrderStateException
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.fakedao.order.FakeOrderDao
import com.pdl.ticketdrop.fakedao.seat.FakeEventSeatDao
import com.pdl.ticketdrop.fakeport.payment.FakePaymentPort
import com.pdl.ticketdrop.fakeport.payment.FakeTicketExportPort
import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.PayOrderUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.Executors

class PaymentUseCasesTest {

    private val now = Instant.parse("2026-11-10T10:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val seatDao = FakeEventSeatDao(
        EventSeatDto(10, 1, "VIP", "A", 1, "VIP", SeatStatus.FREE),
        EventSeatDto(11, 1, "VIP", "A", 2, "VIP", SeatStatus.FREE),
    )
    private val orderDao = FakeOrderDao()
    private val paymentPort = FakePaymentPort()
    private val tickets = FakeTicketExportPort()
    private val ticketPool = Executors.newFixedThreadPool(2)

    private val orderId = orderDao.create(
        NewOrderDto(
            1, "alice", PriceDto(BigDecimal("300.00"), "JOD"),
            listOf(OrderItemDto(10, BigDecimal("150.00")), OrderItemDto(11, BigDecimal("150.00"))),
        ),
        now,
    ).also { id ->
        listOf(10L, 11L).forEach { seatDao.tryHold(1, it, SeatHoldDto(id, "alice", now.plusSeconds(300))) }
    }

    private val pay = PayOrderUseCaseImpl(orderDao, paymentPort, BigDecimal("1.00"))
    private val confirm = ConfirmPurchaseUseCaseImpl(orderDao, seatDao, tickets, ticketPool, clock)
    private val fail = FailPurchaseUseCaseImpl(orderDao, seatDao, clock)

    @AfterEach
    fun stopPool() = ticketPool.shutdown()

    @Test
    fun `pay charges the order total plus a service fee per seat`() {
        val res = pay.execute(PayOrderUseCaseReq(orderId))

        assertThat(res.status).isEqualTo(OrderStatus.PENDING_PAYMENT)
        assertThat(res.charged.amount).isEqualByComparingTo("302.00")
        assertThat(paymentPort.requests.single().amount).isEqualByComparingTo("302.00")
        assertThat(paymentPort.requests.single().customerRef).isEqualTo("alice")
    }

    @Test
    fun `pay rejects a missing and a settled order`() {
        assertThatThrownBy { pay.execute(PayOrderUseCaseReq(999)) }.isInstanceOf(NotFoundException::class.java)

        confirm.execute(ConfirmPurchaseUseCaseReq(orderId, "pay-1"))
        assertThatThrownBy { pay.execute(PayOrderUseCaseReq(orderId)) }
            .isInstanceOf(InvalidOrderStateException::class.java)
            .hasMessage("Order $orderId is PAID")
        assertThat(paymentPort.requests).isEmpty()
    }

    @Test
    fun `confirm sells the seats and exports one ticket per seat`() {
        val res = confirm.execute(ConfirmPurchaseUseCaseReq(orderId, "pay-1"))

        assertThat(res.applied).isTrue()
        assertThat(res.ticketCount).isEqualTo(2)
        assertThat(orderDao.findById(orderId)!!.status).isEqualTo(OrderStatus.PAID)
        assertThat(seatDao.statusOf(10)).isEqualTo(SeatStatus.SOLD)
        assertThat(tickets.exported.map { it.eventSeatId }).containsExactlyInAnyOrder(10L, 11L)
        assertThat(tickets.exported.map { it.code }).allMatch { it.matches(Regex("[0-9A-F]{12}")) }.doesNotHaveDuplicates()
    }

    @Test
    fun `confirm is idempotent`() {
        confirm.execute(ConfirmPurchaseUseCaseReq(orderId, "pay-1"))

        val second = confirm.execute(ConfirmPurchaseUseCaseReq(orderId, "pay-1"))

        assertThat(second.applied).isFalse()
        assertThat(tickets.exported).hasSize(2)
    }

    @Test
    fun `fail releases the seats, once`() {
        val res = fail.execute(FailPurchaseUseCaseReq(orderId, "declined"))

        assertThat(res.applied).isTrue()
        assertThat(orderDao.findById(orderId)!!.status).isEqualTo(OrderStatus.FAILED)
        assertThat(seatDao.statusOf(10)).isEqualTo(SeatStatus.FREE)
        assertThat(fail.execute(FailPurchaseUseCaseReq(orderId, "declined")).applied).isFalse()
        assertThat(confirm.execute(ConfirmPurchaseUseCaseReq(orderId, "late")).applied).isFalse()
    }

    @Test
    fun `confirm for an unknown order fails with not found`() {
        assertThatThrownBy { confirm.execute(ConfirmPurchaseUseCaseReq(999, "x")) }.isInstanceOf(NotFoundException::class.java)
    }
}
