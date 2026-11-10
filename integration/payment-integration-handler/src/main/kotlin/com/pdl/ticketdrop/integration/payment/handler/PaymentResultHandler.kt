package com.pdl.ticketdrop.integration.payment.handler

import com.pdl.ticketdrop.enums.PaymentOutcome
import com.pdl.ticketdrop.integration.common.message.PaymentResultMessage
import com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicies
import com.pdl.ticketdrop.service.PurchaseService
import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import org.springframework.stereotype.Component

@Component
class PaymentResultHandler(private val purchaseService: PurchaseService) : MessageHandler<PaymentResultMessage> {
    override val messageType = PaymentResultMessage::class
    override val pool = DispatcherPools.PAYMENTS
    override val retryPolicy = RetryPolicies.transientDataErrors()

    override fun handle(message: PaymentResultMessage) {
        val result = message.result
        when (result.outcome) {
            PaymentOutcome.PAID -> purchaseService.confirm(ConfirmPurchaseUseCaseReq(result.orderId, result.paymentRef ?: "unknown"))
            PaymentOutcome.FAILED -> purchaseService.fail(FailPurchaseUseCaseReq(result.orderId, "payment declined"))
        }
    }
}
