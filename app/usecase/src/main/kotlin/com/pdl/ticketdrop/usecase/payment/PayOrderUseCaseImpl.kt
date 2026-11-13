package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.dto.payment.PaymentRequestDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.exception.InvalidOrderStateException
import com.pdl.ticketdrop.port.PaymentPort
import com.pdl.ticketdrop.usecase.charge.Charge
import com.pdl.ticketdrop.usecase.charge.OrderCharge
import com.pdl.ticketdrop.usecase.charge.ServiceFee
import com.pdl.ticketdrop.usecase.lookup.Lookups
import com.pdl.ticketdrop.usecase.payment.request.PayOrderUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes
import java.math.BigDecimal

class PayOrderUseCaseImpl(
    private val orderDao: OrderDao,
    private val paymentPort: PaymentPort,
    private val serviceFeePerSeat: BigDecimal,
) : PayOrderUseCase {

    override fun execute(request: PayOrderUseCaseReq): PayOrderUseCaseRes {
        val order: OrderDto = Lookups.requireOrder(orderDao, request.orderId)
        if (order.status != OrderStatus.PENDING_PAYMENT) {
            throw InvalidOrderStateException(order.id, order.status)
        }

        val charge: Charge = ServiceFee(OrderCharge(order.total), serviceFeePerSeat, order.items.size)
        val amount: PriceDto = charge.amount()

        val payment = PaymentRequestDto(order.id, amount.amount, amount.currency, order.customerRef)
        paymentPort.requestPayment(payment)

        return PayOrderUseCaseRes(order.id, order.status, amount)
    }
}
