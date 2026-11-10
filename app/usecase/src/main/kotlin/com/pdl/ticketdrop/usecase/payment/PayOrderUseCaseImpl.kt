package com.pdl.ticketdrop.usecase.payment

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.payment.PaymentRequestDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.exception.InvalidOrderStateException
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.port.PaymentPort
import com.pdl.ticketdrop.usecase.payment.request.PayOrderUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.PayOrderUseCaseRes

class PayOrderUseCaseImpl(
    private val orderDao: OrderDao,
    private val paymentPort: PaymentPort,
) : PayOrderUseCase {

    override fun execute(request: PayOrderUseCaseReq): PayOrderUseCaseRes {
        val order = orderDao.findById(request.orderId)
            ?.takeIf { it.customerRef == request.requesterRef }
            ?: throw NotFoundException("Order ${request.orderId} not found")
        if (order.status != OrderStatus.PENDING_PAYMENT) throw InvalidOrderStateException(order.id, order.status)

        paymentPort.requestPayment(PaymentRequestDto(order.id, order.total.amount, order.total.currency, order.customerRef))
        return PayOrderUseCaseRes(order.id, order.status)
    }
}
