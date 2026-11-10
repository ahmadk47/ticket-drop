package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dao.PromoCodeDao
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.dto.payment.PaymentRequestDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.exception.InvalidOrderStateException
import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.port.PaymentPort
import com.pdl.ticketdrop.usecase.charge.Charge
import com.pdl.ticketdrop.usecase.charge.OrderCharge
import com.pdl.ticketdrop.usecase.charge.PromoCodeDiscount
import com.pdl.ticketdrop.usecase.charge.ServiceFee
import com.pdl.ticketdrop.usecase.lookup.requireOwnedOrder
import com.pdl.ticketdrop.usecase.payment.request.PayOrderUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes
import java.math.BigDecimal

class PayOrderUseCaseImpl(
    private val orderDao: OrderDao,
    private val promoCodeDao: PromoCodeDao,
    private val paymentPort: PaymentPort,
    private val serviceFeePerSeat: BigDecimal,
) : PayOrderUseCase {

    override fun execute(request: PayOrderUseCaseReq): PayOrderUseCaseRes {
        val order = orderDao.requireOwnedOrder(request.orderId, request.requesterRef)
        if (order.status != OrderStatus.PENDING_PAYMENT) throw InvalidOrderStateException(order.id, order.status)

        val charged = chargeFor(order, request.promoCode).amount()
        paymentPort.requestPayment(PaymentRequestDto(order.id, charged.amount, charged.currency, order.customerRef))
        return PayOrderUseCaseRes(order.id, order.status, charged)
    }

    private fun chargeFor(order: OrderDto, promoCode: String?): Charge {
        val tickets = promoCode?.takeIf { it.isNotBlank() }
            ?.let { PromoCodeDiscount(OrderCharge(order.total), redeem(it.uppercase(), order.eventId)) }
            ?: OrderCharge(order.total)
        return ServiceFee(tickets, serviceFeePerSeat, order.items.size)
    }

    private fun redeem(code: String, eventId: Long): Int =
        promoCodeDao.redeem(code, eventId) ?: throw ValidationException("Promo code $code is not valid for this order")
}
