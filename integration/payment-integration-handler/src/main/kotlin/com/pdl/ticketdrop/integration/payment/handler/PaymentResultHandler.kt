package com.pdl.ticketdrop.integration.payment.handler

import com.pdl.ticketdrop.dto.payment.PaymentResultDto
import com.pdl.ticketdrop.enums.PaymentOutcome
import com.pdl.ticketdrop.integration.common.message.PaymentResultMessage
import com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicies
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicy
import com.pdl.ticketdrop.service.PurchaseService
import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import org.springframework.stereotype.Component
import kotlin.reflect.KClass

@Component
class PaymentResultHandler(private val purchaseService: PurchaseService) : MessageHandler<PaymentResultMessage> {
    override val messageType: KClass<PaymentResultMessage> = PaymentResultMessage::class
    override val pool: String = DispatcherPools.PAYMENTS
    override val retryPolicy: RetryPolicy = RetryPolicies.transientDataErrors()

    override fun handle(message: PaymentResultMessage) {
        val result: PaymentResultDto = message.result
        if (result.outcome == PaymentOutcome.PAID) {
            var paymentRef: String? = result.paymentRef
            if (paymentRef == null) {
                paymentRef = "unknown"
            }
            purchaseService.confirm(ConfirmPurchaseUseCaseReq(result.orderId, paymentRef))
        } else {
            purchaseService.fail(FailPurchaseUseCaseReq(result.orderId, "payment declined"))
        }
    }
}
